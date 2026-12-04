package com.campus.market.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.market.dto.ProductForm;
import com.campus.market.entity.Product;

import java.util.List;
import java.util.Map;

public interface ProductService {

    /** 商家发布商品，保存后进入待审核状态 */
    Long publish(Long sellerId, ProductForm form);

    /** 商家修改商品，修改后重新进入待审核状态 */
    void update(Long sellerId, Long productId, ProductForm form);

    /** 商家下架自己的商品 */
    void offShelf(Long sellerId, Long productId);

    /** 商家重新上架自己的商品 */
    void onShelf(Long sellerId, Long productId, ProductForm form);

    /** 商品搜索分页，sort 取值 priceAsc priceDesc sold rating new */
    IPage<Map<String, Object>> search(String keyword, String category, Long sellerId,
            String sort, int page, int size);

    /** 商品详情，包含图片列表与卖家店铺信息 */
    Map<String, Object> detail(Long productId);

    /** 商家的商品管理列表，包含全部状态 */
    List<Map<String, Object>> myProducts(Long sellerId);

    /** 首页轮播图商品 */
    List<Map<String, Object>> bannerProducts();

    /** 商品分类列表 */
    List<String> categories();

    /** 商品评价列表 */
    List<Map<String, Object>> productReviews(Long productId);

    /** 店铺维度最新评价，汇总该商家所有商品的评价 */
    List<Map<String, Object>> sellerReviews(Long sellerId);

    /** 校验商品属于指定卖家 */
    Product checkOwner(Long sellerId, Long productId);
}
