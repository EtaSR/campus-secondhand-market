package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.entity.OperationLog;
import com.campus.market.service.AdminService;
import com.campus.market.service.OperationLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 管理员控制器
 * 所有接口要求管理员角色
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController extends BaseController {

    @Autowired
    private AdminService adminService;
    @Autowired
    private OperationLogService operationLogService;

    @GetMapping("/users/waitAudit")
    public Result<List<Map<String, Object>>> waitAuditUsers() {
        requireAdmin();
        return Result.ok(adminService.waitAuditUsers());
    }

    @PostMapping("/users/{id}/audit")
    public Result<Void> auditUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireAdmin();
        boolean agree = Boolean.parseBoolean(String.valueOf(body.get("agree")));
        adminService.auditUser(id, agree);
        operationLogService.record(currentUserId(), "审核用户", "用户ID " + id + "：" + (agree ? "通过" : "拒绝"));
        return Result.ok();
    }

    @GetMapping("/products/waitAudit")
    public Result<List<Map<String, Object>>> waitAuditProducts() {
        requireAdmin();
        return Result.ok(adminService.waitAuditProducts());
    }

    @PostMapping("/products/{id}/audit")
    public Result<Void> auditProduct(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireAdmin();
        boolean agree = Boolean.parseBoolean(String.valueOf(body.get("agree")));
        adminService.auditProduct(id, agree);
        operationLogService.record(currentUserId(), "审核商品", "商品ID " + id + "：" + (agree ? "通过上架" : "拒绝"));
        return Result.ok();
    }

    @GetMapping("/users")
    public Result<List<Map<String, Object>>> users(@RequestParam(required = false) String keyword) {
        requireAdmin();
        return Result.ok(adminService.userList(keyword));
    }

    @PutMapping("/users")
    public Result<Void> updateUser(@RequestBody Map<String, Object> body) {
        requireAdmin();
        adminService.updateUser(body);
        return Result.ok();
    }

    @DeleteMapping("/users/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        requireAdmin();
        adminService.deleteUser(id);
        return Result.ok();
    }

    @PostMapping("/users/{id}/recharge")
    public Result<Void> recharge(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireAdmin();
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        adminService.recharge(id, amount);
        return Result.ok();
    }

    @PostMapping("/users/{id}/level")
    public Result<Void> setLevel(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireAdmin();
        int level = Integer.parseInt(String.valueOf(body.get("level")));
        adminService.setLevel(id, level);
        return Result.ok();
    }

    @PostMapping("/merchants/adjustLevels")
    public Result<Integer> adjustLevels() {
        requireAdmin();
        int count = adminService.autoAdjustLevels();
        operationLogService.record(currentUserId(), "调整商家等级", "按满意度与交易额自动调整 " + count + " 个商家");
        return Result.ok(count);
    }

    @PostMapping("/users/{id}/ban")
    public Result<Void> ban(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireAdmin();
        int days = Integer.parseInt(String.valueOf(body.get("days")));
        adminService.ban(id, days);
        operationLogService.record(currentUserId(), "封禁用户",
                "用户ID " + id + "，封禁 " + (days == -1 ? "永久" : days + " 天"));
        return Result.ok();
    }

    @PostMapping("/users/{id}/unban")
    public Result<Void> unban(@PathVariable Long id) {
        requireAdmin();
        adminService.unban(id);
        operationLogService.record(currentUserId(), "解禁用户", "用户ID " + id);
        return Result.ok();
    }

    @PostMapping("/users/{id}/closeShop")
    public Result<Void> closeShop(@PathVariable Long id) {
        requireAdmin();
        adminService.closeShop(id);
        return Result.ok();
    }

    @PostMapping("/users/{id}/openShop")
    public Result<Void> openShop(@PathVariable Long id){
        requireAdmin();
        adminService.openShop(id);
        return Result.ok();
    }

    @PostMapping("/products/{id}/banner")
    public Result<Void> setBanner(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireAdmin();
        boolean banner = Boolean.parseBoolean(String.valueOf(body.get("banner")));
        adminService.setBanner(id, banner);
        return Result.ok();
    }

    /** 全部商品列表，管理员可在这里设置首页轮播推荐位 */
    @GetMapping("/products")
    public Result<List<Map<String, Object>>> products(@RequestParam(required = false) String keyword) {
        requireAdmin();
        return Result.ok(adminService.productList(keyword));
    }

    @PostMapping("/blacklist/platform/{userId}")
    public Result<Void> platformBlack(@PathVariable Long userId) {
        requireAdmin();
        adminService.addBlacklist(0L, userId);
        operationLogService.record(currentUserId(), "平台拉黑", "用户ID " + userId);
        return Result.ok();
    }

    @DeleteMapping("/blacklist/platform/{userId}")
    public Result<Void> platformUnblack(@PathVariable Long userId) {
        requireAdmin();
        adminService.removeBlacklist(0L, userId);
        operationLogService.record(currentUserId(), "平台解除拉黑", "用户ID " + userId);
        return Result.ok();
    }

    /** 操作日志，管理员可查看审核、封禁、拉黑等操作记录 */
    @GetMapping("/logs")
    public Result<List<OperationLog>> logs() {
        requireAdmin();
        return Result.ok(operationLogService.latest());
    }

    @GetMapping("/blacklist")
    public Result<List<Map<String, Object>>> blacklist() {
        requireAdmin();
        return Result.ok(adminService.blacklist());
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        requireAdmin();
        return Result.ok(adminService.stats());
    }
}
