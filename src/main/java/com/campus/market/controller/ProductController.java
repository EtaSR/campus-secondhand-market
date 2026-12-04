package com.campus.market.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.market.common.Result;
import com.campus.market.dto.ProductForm;
import com.campus.market.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 商品控制器
 * 列表、详情、搜索、轮播为公开接口，发布与管理需要商家登录
 */
@RestController
public class ProductController extends BaseController {

    @Autowired
    private ProductService productService;

    /**
     * 商品搜索分页
     * 参数 keyword 关键字 category 分类 sellerId 店铺
     * sort 排序规则 new priceAsc priceDesc sold rating
     */
    @GetMapping("/api/products/list")
    public Result<IPage<Map<String, Object>>> list(@RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String category,
                                                   @RequestParam(required = false) Long sellerId,
                                                   @RequestParam(required = false, defaultValue = "new") String sort,
                                                   @RequestParam(required = false, defaultValue = "1") int page,
                                                   @RequestParam(required = false, defaultValue = "12") int size) {
        return Result.ok(productService.search(keyword, category, sellerId, sort, page, size));
    }

    @GetMapping("/api/products/detail/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    @GetMapping("/api/products/categories")
    public Result<List<String>> categories() {
        return Result.ok(productService.categories());
    }

    @GetMapping("/api/products/banner")
    public Result<List<Map<String, Object>>> banner() {
        return Result.ok(productService.bannerProducts());
    }

    /** 商家发布商品 */
    @PostMapping("/api/products/publish")
    public Result<Long> publish(@RequestBody ProductForm form) {
        requireMerchant();
        return Result.ok(productService.publish(currentUserId(), form));
    }

    /** 商家修改商品 */
    @PutMapping("/api/products/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ProductForm form) {
        requireMerchant();
        productService.update(currentUserId(), id, form);
        return Result.ok();
    }

    /** 商家下架商品 */
    @PostMapping("/api/products/{id}/offShelf")
    public Result<Void> offShelf(@PathVariable Long id) {
        requireMerchant();
        productService.offShelf(currentUserId(), id);
        return Result.ok();
    }

    /** 商家重新上架商品 */
    @PostMapping("/api/products/{id}/onShelf")
    public Result<Void> onShelf(@PathVariable Long id, @RequestBody ProductForm form) {
        requireMerchant();
        productService.onShelf(currentUserId(), id, form);
        return Result.ok();
    }

    /** 商家自己的商品管理列表，包含全部状态 */
    @GetMapping("/api/products/my")
    public Result<List<Map<String, Object>>> myProducts() {
        requireMerchant();
        return Result.ok(productService.myProducts(currentUserId()));
    }

    /** 商品评价列表，公开 */
    @GetMapping("/api/reviews/product/{id}")
    public Result<List<Map<String, Object>>> productReviews(@PathVariable Long id) {
        return Result.ok(productService.productReviews(id));
    }
}
