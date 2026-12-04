package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.service.AdminService;
import com.campus.market.service.OperationLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 商家黑名单控制器
 * 商家可以拉黑恶意买家，被拉黑后不能在该店铺购买
 */
@RestController
@RequestMapping("/api/merchant/blacklist")
public class MerchantBlacklistController extends BaseController {

    @Autowired
    private AdminService adminService;
    @Autowired
    private OperationLogService operationLogService;

    @PostMapping("/{userId}")
    public Result<Void> add(@PathVariable Long userId) {
        requireMerchant();
        adminService.addBlacklist(currentUserId(), userId);
        operationLogService.record(currentUserId(), "商家拉黑买家", "买家ID " + userId);
        return Result.ok();
    }

    @DeleteMapping("/{userId}")
    public Result<Void> remove(@PathVariable Long userId) {
        requireMerchant();
        adminService.removeBlacklist(currentUserId(), userId);
        operationLogService.record(currentUserId(), "商家解除拉黑", "买家ID " + userId);
        return Result.ok();
    }

    @GetMapping
    public Result<List<Map<String, Object>>> myBlacklist() {
        requireMerchant();
        // 商家视角的黑名单按 blockerId 查询
        List<Map<String, Object>> all = adminService.blacklist();
        Long sellerId = currentUserId();
        List<Map<String, Object>> mine = new java.util.ArrayList<>();
        for (Map<String, Object> item : all) {
            if (sellerId.equals(item.get("blockerId"))) {
                mine.add(item);
            }
        }
        Collections.sort(mine, (a, b) -> String.valueOf(b.get("createTime")).compareTo(String.valueOf(a.get("createTime"))));
        return Result.ok(mine);
    }
}
