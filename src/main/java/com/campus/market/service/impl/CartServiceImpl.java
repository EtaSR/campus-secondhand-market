package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.Constants;
import com.campus.market.entity.CartItem;
import com.campus.market.entity.Product;
import com.campus.market.entity.ProductImage;
import com.campus.market.entity.User;
import com.campus.market.mapper.CartMapper;
import com.campus.market.mapper.ProductImageMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CartServiceImpl implements CartService {

    @Autowired
    private CartMapper cartMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ProductImageMapper productImageMapper;

    @Override
    public void add(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("数量必须大于 0");
        }
        Product product = productMapper.selectById(productId);
        if (product == null || product.getStatus() != Constants.PRODUCT_ON_SALE) {
            throw new BusinessException("商品不在售");
        }
        CartItem exist = cartMapper.selectOne(new QueryWrapper<CartItem>()
                .eq("user_id", userId).eq("product_id", productId));
        if (exist != null) {
            exist.setQuantity(exist.getQuantity() + quantity);
            cartMapper.updateById(exist);
        } else {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(quantity);
            item.setCreateTime(LocalDateTime.now());
            cartMapper.insert(item);
        }
    }

    @Override
    public List<Map<String, Object>> list(Long userId) {
        List<CartItem> items = cartMapper.selectList(new QueryWrapper<CartItem>()
                .eq("user_id", userId).orderByDesc("create_time"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CartItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            if (product == null) {
                continue;
            }

            // 查询第一张商品图
            ProductImage firstImg = productImageMapper.selectOne(new QueryWrapper<ProductImage>()
                    .eq("product_id", product.getId()));
            String imgUrl = firstImg == null ? "" : firstImg.getUrl();

            Map<String, Object> row = new HashMap<>();
            row.put("cartId", item.getId());
            row.put("productId", product.getId());
            row.put("name", product.getName());
            row.put("price", product.getPrice());
            row.put("quantity", item.getQuantity());
            row.put("stock", product.getStock());
            row.put("onSale", product.getStatus() == Constants.PRODUCT_ON_SALE);
            row.put("sellerId", product.getSellerId());
            row.put("image", imgUrl);
            User seller = userMapper.selectById(product.getSellerId());
            row.put("shopName", seller == null ? "" : seller.getShopName());
            rows.add(row);
        }
        return rows;
    }

    @Override
    public void updateQuantity(Long userId, Long cartId, int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("数量必须大于 0");
        }
        CartItem item = cartMapper.selectById(cartId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException("购物车条目不存在");
        }
        item.setQuantity(quantity);
        cartMapper.updateById(item);
    }

    @Override
    public void remove(Long userId, Long cartId) {
        CartItem item = cartMapper.selectById(cartId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException("购物车条目不存在");
        }
        cartMapper.deleteById(cartId);
    }
}
