package com.campus.market.service;

import java.util.List;
import java.util.Map;

public interface UserService {

    /** 当前登录用户信息 */
    Map<String, Object> profile(Long userId);

    /** 修改个人资料 */
    void updateProfile(Long userId, Map<String, Object> body);

    /** 钱包流水 */
    List<Map<String, Object>> walletLogs(Long userId);

    /** 店铺信息，包含等级好评率等 */
    Map<String, Object> shopInfo(Long sellerId);
}
