package com.campus.market.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface AdminService {

    /** 待审核用户列表 */
    List<Map<String, Object>> waitAuditUsers();

    /** 审核用户注册，agree 为 true 通过，否则拒绝并删除记录 */
    void auditUser(Long userId, boolean agree);

    /** 待审核商品列表 */
    List<Map<String, Object>> waitAuditProducts();

    /** 审核商品，通过后商品上架 */
    void auditProduct(Long productId, boolean agree);

    /** 全部用户列表，支持按用户名搜索 */
    List<Map<String, Object>> userList(String keyword);

    /** 修改用户信息 */
    void updateUser(Map<String, Object> body);

    /** 删除用户 */
    void deleteUser(Long userId);

    /** 给用户钱包充值 */
    void recharge(Long userId, BigDecimal amount);

    /** 设置商家等级 */
    void setLevel(Long userId, int level);

    /** 根据商家好评率与交易额动态调整商家等级，返回调整数量 */
    int autoAdjustLevels();

    /** 限时封禁商家，banDays 天内不允许发布新商品 */
    void ban(Long userId, int banDays);

    /** 解除封禁 */
    void unban(Long userId);

    /** 店铺整体下架，全部在售商品下架 */
    void closeShop(Long userId);

    /** 恢复开店，整体下架的商品全部上架 */
    void openShop(Long userId);


    /** 设置或取消商品轮播推荐位 */
    void setBanner(Long productId, boolean banner);

    /** 全部商品列表，支持按名称搜索，用于管理员设置首页轮播 */
    List<Map<String, Object>> productList(String keyword);

    /** 拉黑用户，blockerId 传 0 表示平台拉黑 */
    void addBlacklist(Long blockerId, Long blockedUserId);

    /** 移除拉黑 */
    void removeBlacklist(Long blockerId, Long blockedUserId);

    /** 拉黑列表 */
    List<Map<String, Object>> blacklist();

    /** 数据统计，用于管理首页 */
    Map<String, Object> stats();
}
