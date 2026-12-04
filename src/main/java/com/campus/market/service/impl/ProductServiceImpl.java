package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.BusinessException;
import com.campus.market.common.Constants;
import com.campus.market.dto.ProductForm;
import com.campus.market.entity.Product;
import com.campus.market.entity.ProductImage;
import com.campus.market.entity.Review;
import com.campus.market.entity.User;
import com.campus.market.mapper.ProductImageMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.ReviewMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    /** 排序白名单，防止排序参数拼进 SQL */
    private static final Map<String, String> SORT_MAP = new HashMap<>();

    static {
        SORT_MAP.put("new", "p.create_time DESC");
        SORT_MAP.put("priceAsc", "p.price ASC");
        SORT_MAP.put("priceDesc", "p.price DESC");
        SORT_MAP.put("sold", "p.sold DESC");
        // 好评率取卖家 4 星及以上评价占全部评价的比例
        SORT_MAP.put("rating",
                "(SELECT COUNT(*) FROM review r WHERE r.seller_id = p.seller_id AND r.product_rating >= 4) / " +
                "IFNULL((SELECT COUNT(*) FROM review r2 WHERE r2.seller_id = p.seller_id), 1) DESC");
    }

    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private ProductImageMapper productImageMapper;
    @Autowired
    private ReviewMapper reviewMapper;
    @Autowired
    private UserMapper userMapper;

    @Override
    @Transactional
    public Long publish(Long sellerId, ProductForm form) {
        User seller = userMapper.selectById(sellerId);
        if (seller == null || seller.getRole() != Constants.ROLE_MERCHANT) {
            throw new BusinessException("只有商家可以发布商品");
        }
        if(seller.getStatus() == Constants.USER_FOREVER_BAN){
            throw new BusinessException("账号永久封禁，不能发布商品");
        }
        if(seller.getStatus() == Constants.USER_BANNED && (seller.getBanUntil() != null && seller.getBanUntil().isAfter(LocalDateTime.now()))){
            throw new BusinessException("账号处于限时封禁期，不能发布新商品，解禁时间 " + seller.getBanUntil());
        }
        if (seller.getStatus() != Constants.USER_NORMAL) {
            throw new BusinessException("账号状态异常，不能发布商品");
        }

        checkForm(form);

        Product product = new Product();
        copyForm(product, form);
        product.setSellerId(sellerId);
        product.setSold(0);
        product.setStatus(Constants.PRODUCT_WAIT_AUDIT);
        product.setBanner(0);
        product.setCreateTime(LocalDateTime.now());
        product.setUpdateTime(LocalDateTime.now());
        productMapper.insert(product);
        saveImages(product.getId(), form.images);
        return product.getId();
    }

    @Override
    @Transactional
    public void update(Long sellerId, Long productId, ProductForm form) {
        checkOwner(sellerId, productId);
        checkForm(form);
        Product product = productMapper.selectById(productId);
        copyForm(product, form);
        // 修改后重新进入待审核状态
        product.setStatus(Constants.PRODUCT_WAIT_AUDIT);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        productImageMapper.delete(new QueryWrapper<ProductImage>().eq("product_id", productId));
        saveImages(productId, form.images);
    }

    @Override
    public void offShelf(Long sellerId, Long productId) {
        Product product = checkOwner(sellerId, productId);
        product.setStatus(Constants.PRODUCT_OFF_SHELF);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
    }

    @Override
    @Transactional
    public void onShelf(Long sellerId, Long productId, ProductForm form) {
        Product product = checkOwner(sellerId, productId);
        // 校验：商品必须是【已下架】状态才能上架，防止重复上架
        if (product.getStatus() != Constants.PRODUCT_OFF_SHELF) {
            throw new BusinessException("只有已下架商品可以重新上架");
        }
        checkForm(form);
        copyForm(product, form);
        // 重新上架，进入待审核（和编辑商品逻辑统一）
        product.setStatus(Constants.PRODUCT_WAIT_AUDIT);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        productImageMapper.delete(new QueryWrapper<ProductImage>().eq("product_id", productId));
        saveImages(productId, form.images);
    }


    @Override
    public IPage<Map<String, Object>> search(String keyword, String category, Long sellerId,
                                              String sort, int page, int size) {
        String sortExpr = SORT_MAP.get(sort == null ? "new" : sort);
        if (sortExpr == null) {
            sortExpr = SORT_MAP.get("new");
        }
        Page<Product> p = new Page<>(page, size);
        IPage<Product> result = productMapper.searchProducts(p, keyword, category, sellerId, sortExpr);

        List<Long> productIds = result.getRecords().stream().map(Product::getId).collect(Collectors.toList());
        Map<Long, List<String>> imageMap = loadImages(productIds);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Product product : result.getRecords()) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", product.getId());
            row.put("name", product.getName());
            row.put("category", product.getCategory());
            row.put("price", product.getPrice());
            row.put("originalPrice", product.getOriginalPrice());
            row.put("stock", product.getStock());
            row.put("sold", product.getSold());
            row.put("condition", product.getCondition());
            row.put("negotiable", product.getNegotiable());
            List<String> imgs = imageMap.getOrDefault(product.getId(), Collections.emptyList());
            row.put("image", imgs.isEmpty() ? "" : imgs.get(0));
            User seller = userMapper.selectById(product.getSellerId());
            if (seller != null) {
                row.put("sellerId", seller.getId());
                row.put("shopName", seller.getShopName());
            }
            rows.add(row);
        }

        Page<Map<String, Object>> view = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        view.setRecords(rows);
        return view;
    }

    @Override
    public Map<String, Object> detail(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        Map<String, Object> map = new HashMap<>();
        map.put("id", product.getId());
        map.put("name", product.getName());
        map.put("category", product.getCategory());
        map.put("size", product.getSize());
        map.put("price", product.getPrice());
        map.put("originalPrice", product.getOriginalPrice());
        map.put("stock", product.getStock());
        map.put("sold", product.getSold());
        map.put("description", product.getDescription());
        map.put("condition", product.getCondition());
        map.put("negotiable", product.getNegotiable());
        map.put("status", product.getStatus());
        List<String> imgs = loadImages(Collections.singletonList(productId))
                .getOrDefault(productId, Collections.emptyList());
        map.put("images", imgs);
        User seller = userMapper.selectById(product.getSellerId());
        if (seller != null) {
            map.put("sellerId", seller.getId());
            map.put("shopName", seller.getShopName());
            map.put("level", seller.getLevel());
            Map<String, Object> rate = sellerRating(seller.getId());
            map.put("goodRate", rate.get("goodRate"));
        }
        return map;
    }

    @Override
    public List<Map<String, Object>> myProducts(Long sellerId) {
        List<Product> list = productMapper.selectList(
                new QueryWrapper<Product>().eq("seller_id", sellerId).orderByDesc("create_time"));
        List<Long> ids = list.stream().map(Product::getId).collect(Collectors.toList());
        Map<Long, List<String>> imageMap = loadImages(ids);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Product p : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", p.getId());
            row.put("name", p.getName());
            row.put("category", p.getCategory());
            row.put("price", p.getPrice());
            row.put("stock", p.getStock());
            row.put("sold", p.getSold());
            row.put("status", p.getStatus());
            row.put("banner", p.getBanner());
            List<String> imgs = imageMap.getOrDefault(p.getId(), Collections.emptyList());
            row.put("image", imgs.isEmpty() ? "" : imgs.get(0));
            rows.add(row);
        }
        return rows;
    }

    @Override
    public List<Map<String, Object>> bannerProducts() {
        List<Product> list = productMapper.selectList(new QueryWrapper<Product>()
                .eq("status", Constants.PRODUCT_ON_SALE)
                .eq("banner", 1)
                .orderByDesc("sold")
                .last("limit 5"));
        List<Long> ids = list.stream().map(Product::getId).collect(Collectors.toList());
        Map<Long, List<String>> imageMap = loadImages(ids);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Product p : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", p.getId());
            row.put("name", p.getName());
            row.put("price", p.getPrice());
            List<String> imgs = imageMap.getOrDefault(p.getId(), Collections.emptyList());
            row.put("image", imgs.isEmpty() ? "" : imgs.get(0));
            rows.add(row);
        }
        return rows;
    }

    @Override
    public List<String> categories() {
        List<Product> list = productMapper.selectList(
                new QueryWrapper<Product>().eq("status", Constants.PRODUCT_ON_SALE).select("DISTINCT category"));
        return list.stream().map(Product::getCategory).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> productReviews(Long productId) {
        List<Review> list = reviewMapper.selectList(new QueryWrapper<Review>()
                .eq("product_id", productId).orderByDesc("create_time"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Review r : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", r.getId());
            row.put("productRating", r.getProductRating());
            row.put("serviceRating", r.getServiceRating());
            row.put("content", r.getContent());
            row.put("imgUrl", r.getImgUrl());
            row.put("createTime", r.getCreateTime());
            User buyer = userMapper.selectById(r.getBuyerId());
            row.put("buyerName", buyer == null ? "已注销用户" : buyer.getUsername());
            rows.add(row);
        }
        return rows;
    }

    @Override
    public List<Map<String, Object>> sellerReviews(Long sellerId) {
        List<Review> list = reviewMapper.selectList(new QueryWrapper<Review>()
                .eq("seller_id", sellerId).orderByDesc("create_time").last("limit 10"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Review r : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", r.getId());
            row.put("productRating", r.getProductRating());
            row.put("serviceRating", r.getServiceRating());
            row.put("content", r.getContent());
            row.put("imgUrl", r.getImgUrl());
            row.put("createTime", r.getCreateTime());
            Product product = productMapper.selectById(r.getProductId());
            row.put("productId", r.getProductId());
            row.put("productName", product == null ? "已下架商品" : product.getName());
            User buyer = userMapper.selectById(r.getBuyerId());
            row.put("buyerName", buyer == null ? "已注销用户" : buyer.getUsername());
            rows.add(row);
        }
        return rows;
    }

    @Override
    public Product checkOwner(Long sellerId, Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        if (!product.getSellerId().equals(sellerId)) {
            throw new BusinessException("只能操作自己发布的商品");
        }
        return product;
    }

    /** 卖家好评率与平均服务态度分 */
    public Map<String, Object> sellerRating(Long sellerId) {
        List<Review> list = reviewMapper.selectList(
                new QueryWrapper<Review>().eq("seller_id", sellerId));
        Map<String, Object> map = new HashMap<>();
        if (list.isEmpty()) {
            map.put("goodRate", "暂无");
            map.put("avgService", "暂无");
            return map;
        }
        long good = list.stream().filter(r -> r.getProductRating() >= 4).count();
        map.put("goodRate", Math.round(good * 1000.0 / list.size()) / 10.0 + "%");
        double avgService = list.stream().mapToInt(Review::getServiceRating).average().orElse(0);
        map.put("avgService", Math.round(avgService * 10) / 10.0);
        return map;
    }

    private void checkForm(ProductForm form) {
        if (form.name == null || form.name.trim().isEmpty()) {
            throw new BusinessException("请填写商品名称");
        }
        if (form.price == null || form.price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("价格必须大于 0");
        }
        if (form.stock == null || form.stock <= 0) {
            throw new BusinessException("数量必须大于 0");
        }
        if (form.images == null || form.images.isEmpty()) {
            throw new BusinessException("请至少上传一张商品图片");
        }
    }

    private void copyForm(Product product, ProductForm form) {
        product.setName(form.name.trim());
        product.setCategory(form.category);
        product.setSize(form.size);
        product.setPrice(form.price);
        product.setOriginalPrice(form.originalPrice);
        product.setStock(form.stock);
        product.setDescription(form.description);
        product.setCondition(form.condition);
        product.setNegotiable(form.negotiable == null ? 0 : form.negotiable);
    }

    private void saveImages(Long productId, List<String> images) {
        if (images == null) {
            return;
        }
        for (String url : images) {
            ProductImage image = new ProductImage();
            image.setProductId(productId);
            image.setUrl(url);
            productImageMapper.insert(image);
        }
    }

    private Map<Long, List<String>> loadImages(List<Long> productIds) {
        Map<Long, List<String>> map = new HashMap<>();
        if (productIds == null || productIds.isEmpty()) {
            return map;
        }
        List<ProductImage> images = productImageMapper.selectList(
                new QueryWrapper<ProductImage>().in("product_id", productIds).orderByAsc("id"));
        for (ProductImage image : images) {
            map.computeIfAbsent(image.getProductId(), k -> new ArrayList<>()).add(image.getUrl());
        }
        return map;
    }
}
