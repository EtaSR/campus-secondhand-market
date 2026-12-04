package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.entity.Review;
import com.campus.market.entity.User;
import com.campus.market.entity.WalletLog;
import com.campus.market.mapper.ReviewMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.mapper.WalletLogMapper;
import com.campus.market.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WalletLogMapper walletLogMapper;
    @Autowired
    private ReviewMapper reviewMapper;

    @Override
    public Map<String, Object> profile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return AuthServiceImpl.toView(user);
    }

    @Override
    public void updateProfile(Long userId, Map<String, Object> body) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (body.containsKey("phone") && body.get("phone") != null) {
            user.setPhone((String) body.get("phone"));
        }
        if (body.containsKey("email") && body.get("email") != null) {
            user.setEmail((String) body.get("email"));
        }
        if (body.containsKey("city") && body.get("city") != null) {
            user.setCity((String) body.get("city"));
        }
        if (body.containsKey("shopName") && body.get("shopName") != null) {
            user.setShopName((String) body.get("shopName"));
        }
        if (body.containsKey("password") && body.get("password") != null) {
            String password = (String) body.get("password");
            if (password.length() < 6) {
                throw new BusinessException("密码至少 6 位");
            }
            user.setPassword(password);
        }
        user.setUpdateTime(java.time.LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public List<Map<String, Object>> walletLogs(Long userId) {
        List<WalletLog> logs = walletLogMapper.selectList(
                new QueryWrapper<WalletLog>().eq("user_id", userId).orderByDesc("create_time"));
        return logs.stream().map(l -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", l.getId());
            map.put("type", l.getType());
            map.put("amount", l.getAmount());
            map.put("balanceAfter", l.getBalanceAfter());
            map.put("orderId", l.getOrderId());
            map.put("remark", l.getRemark());
            map.put("createTime", l.getCreateTime());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> shopInfo(Long sellerId) {
        User seller = userMapper.selectById(sellerId);
        if (seller == null || seller.getRole() != com.campus.market.common.Constants.ROLE_MERCHANT) {
            throw new BusinessException("店铺不存在");
        }
        Map<String, Object> map = AuthServiceImpl.toView(seller);
        List<Review> reviews = reviewMapper.selectList(
                new QueryWrapper<Review>().eq("seller_id", sellerId));
        if (reviews.isEmpty()) {
            map.put("goodRate", "暂无");
            map.put("avgService", "暂无");
            map.put("reviewCount", 0);
        } else {
            long good = reviews.stream().filter(r -> r.getProductRating() >= 4).count();
            map.put("goodRate", Math.round(good * 1000.0 / reviews.size()) / 10.0 + "%");
            map.put("avgService", Math.round(reviews.stream()
                    .mapToInt(Review::getServiceRating).average().orElse(0) * 10) / 10.0);
            map.put("reviewCount", reviews.size());
        }
        return map;
    }
}
