package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 购物车控制器
 */
@RestController
@RequestMapping("/api/cart")
public class CartController extends BaseController {

    @Autowired
    private CartService cartService;

    @PostMapping
    public Result<Void> add(@RequestBody Map<String, Object> body) {
        Long productId = Long.valueOf(String.valueOf(body.get("productId")));
        Integer quantity = Integer.valueOf(String.valueOf(body.getOrDefault("quantity", 1)));
        cartService.add(currentUserId(), productId, quantity);
        return Result.ok();
    }

    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(cartService.list(currentUserId()));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer quantity = Integer.valueOf(String.valueOf(body.get("quantity")));
        cartService.updateQuantity(currentUserId(), id, quantity);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        cartService.remove(currentUserId(), id);
        return Result.ok();
    }
}
