package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.service.ProductService;
import com.campus.market.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 店铺控制器
 * 店铺维度展示商品、库存、历史销量与购买者评价
 */
@RestController
@RequestMapping("/api/shop")
public class ShopController extends BaseController {

    @Autowired
    private UserService userService;
    @Autowired
    private ProductService productService;

    @GetMapping("/{sellerId}")
    public Result<Map<String, Object>> shop(@PathVariable Long sellerId) {
        Map<String, Object> map = new HashMap<>();
        map.put("shop", userService.shopInfo(sellerId));
        map.put("products", productService.search(null, null, sellerId, "new", 1, 100).getRecords());
        map.put("reviews", productService.sellerReviews(sellerId));
        return Result.ok(map);
    }
}
