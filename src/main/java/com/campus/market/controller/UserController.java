package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/api/users")
public class UserController extends BaseController {

    @Autowired
    private UserService userService;

    /** 当前登录用户信息 */
    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(userService.profile(currentUserId()));
    }

    /** 修改个人资料 */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody Map<String, Object> body) {
        userService.updateProfile(currentUserId(), body);
        return Result.ok();
    }

    /** 我的钱包流水 */
    @GetMapping("/wallet")
    public Result<List<Map<String, Object>>> walletLogs() {
        return Result.ok(userService.walletLogs(currentUserId()));
    }

    /** 店铺公开信息 */
    @GetMapping("/shop/{sellerId}")
    public Result<Map<String, Object>> shopInfo(@PathVariable Long sellerId) {
        return Result.ok(userService.shopInfo(sellerId));
    }
}
