package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.Constants;
import com.campus.market.entity.*;
import com.campus.market.mapper.*;
import com.campus.market.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 管理员服务实现
 */
@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private ProductImageMapper productImageMapper;
    @Autowired
    private BlacklistMapper blacklistMapper;
    @Autowired
    private WalletLogMapper walletLogMapper;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private BuyerReviewMapper buyerReviewMapper;
    @Autowired
    private ReviewMapper reviewMapper;

    @Override
    public List<Map<String, Object>> waitAuditUsers() {
        List<User> list = userMapper.selectList(new QueryWrapper<User>()
                .eq("status", Constants.USER_WAIT_AUDIT).orderByAsc("create_time"));
        return list.stream().map(AuthServiceImpl::toView).collect(Collectors.toList());
    }

    @Override
    public void auditUser(Long userId, boolean agree) {
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != Constants.USER_WAIT_AUDIT) {
            throw new BusinessException("该用户不在待审核状态");
        }
        if (agree) {
            user.setStatus(Constants.USER_NORMAL);
            user.setUpdateTime(LocalDateTime.now());
            userMapper.updateById(user);
        } else {
            userMapper.deleteById(userId);
        }
    }

    @Override
    public List<Map<String, Object>> waitAuditProducts() {
        List<Product> list = productMapper.selectList(new QueryWrapper<Product>()
                .eq("status", Constants.PRODUCT_WAIT_AUDIT).orderByAsc("create_time"));
        return list.stream().map(p -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", p.getId());
            map.put("name", p.getName());
            map.put("category", p.getCategory());
            map.put("price", p.getPrice());
            map.put("stock", p.getStock());
            map.put("condition", p.getCondition());
            map.put("description", p.getDescription());
            map.put("status", p.getStatus());
            map.put("banner", p.getBanner());
            User seller = userMapper.selectById(p.getSellerId());
            map.put("sellerId", p.getSellerId());
            map.put("shopName", seller == null ? "" : seller.getShopName());
            List<ProductImage> images = productImageMapper.selectList(
                    new QueryWrapper<ProductImage>().eq("product_id", p.getId()));
            map.put("images", images.stream().map(ProductImage::getUrl).collect(Collectors.toList()));
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public void auditProduct(Long productId, boolean agree) {
        Product product = productMapper.selectById(productId);
        if (product == null || product.getStatus() != Constants.PRODUCT_WAIT_AUDIT) {
            throw new BusinessException("该商品不在待审核状态");
        }
        product.setStatus(agree ? Constants.PRODUCT_ON_SALE : Constants.PRODUCT_OFF_SHELF);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
    }

    @Override
    public List<Map<String, Object>> userList(String keyword) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like("username", keyword.trim());
        }
        wrapper.orderByDesc("create_time");
        List<User> list = userMapper.selectList(wrapper);
        return list.stream().map(u -> {
            Map<String, Object> map = AuthServiceImpl.toView(u);
            map.put("createTime", u.getCreateTime());
            map.put("buyerGoodRate", buyerGoodRate(u.getId()));
            return map;
        }).collect(Collectors.toList());
    }

    /** 买家被商家评价的好评率，4 星及以上占比 */
    private String buyerGoodRate(Long buyerId) {
        List<BuyerReview> list = buyerReviewMapper.selectList(
                new QueryWrapper<BuyerReview>().eq("buyer_id", buyerId));
        if (list.isEmpty()) {
            return "暂无";
        }
        long good = list.stream().filter(r -> r.getRating() >= 4).count();
        return Math.round(good * 1000.0 / list.size()) / 10.0 + "%";
    }

    @Override
    @Transactional
    public int autoAdjustLevels() {
        List<User> merchants = userMapper.selectList(
                new QueryWrapper<User>().eq("role", Constants.ROLE_MERCHANT));
        int changed = 0;
        for (User merchant : merchants) {
            // 已完成订单的交易额
            List<OrderInfo> finished = orderMapper.selectList(new QueryWrapper<OrderInfo>()
                    .eq("seller_id", merchant.getId()).eq("status", Constants.ORDER_FINISHED));
            BigDecimal sales = BigDecimal.ZERO;
            for (OrderInfo order : finished) {
                if (order.getTotalAmount() != null) {
                    sales = sales.add(order.getTotalAmount());
                }
            }
            // 好评率来自买家对商品和服务的评价
            List<Review> reviews = reviewMapper.selectList(
                    new QueryWrapper<Review>().eq("seller_id", merchant.getId()));
            int level = 1;
            if (reviews.size() >= 3) {
                long good = reviews.stream().filter(r -> r.getProductRating() >= 4).count();
                double rate = good * 100.0 / reviews.size();
                double amount = sales.doubleValue();
                if (rate >= 95 && amount >= 5000) {
                    level = 5;
                } else if (rate >= 90 && amount >= 3000) {
                    level = 4;
                } else if (rate >= 80 && amount >= 1000) {
                    level = 3;
                } else if (rate >= 60 && amount >= 300) {
                    level = 2;
                }
            }
            if (merchant.getLevel() == null || merchant.getLevel() != level) {
                merchant.setLevel(level);
                merchant.setUpdateTime(LocalDateTime.now());
                userMapper.updateById(merchant);
                changed++;
            }
        }
        return changed;
    }

    @Override
    public void updateUser(Map<String, Object> body) {
        Long id = Long.valueOf(String.valueOf(body.get("id")));
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (body.containsKey("realName") && body.get("realName") != null) {
            user.setRealName((String) body.get("realName"));
        }
        if (body.containsKey("phone") && body.get("phone") != null) {
            user.setPhone((String) body.get("phone"));
        }
        if (body.containsKey("city") && body.get("city") != null) {
            user.setCity((String) body.get("city"));
        }
        if (body.containsKey("email") && body.get("email") != null) {
            user.setEmail((String) body.get("email"));
        }
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public void deleteUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (user.getRole() == Constants.ROLE_ADMIN) {
            throw new BusinessException("不能删除管理员账号");
        }
        userMapper.deleteById(userId);
    }

    @Override
    @Transactional
    public void recharge(Long userId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("充值金额必须大于 0");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setBalance(user.getBalance().add(amount));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        WalletLog walletLog = new WalletLog();
        walletLog.setUserId(userId);
        walletLog.setType(Constants.LOG_RECHARGE);
        walletLog.setAmount(amount);
        walletLog.setBalanceAfter(user.getBalance());
        walletLog.setRemark("管理员充值");
        walletLog.setCreateTime(LocalDateTime.now());
        walletLogMapper.insert(walletLog);
    }

    @Override
    public void setLevel(Long userId, int level) {
        if (level < 1 || level > 5) {
            throw new BusinessException("商家等级为 1 到 5 级");
        }
        User user = userMapper.selectById(userId);
        if (user == null || user.getRole() != Constants.ROLE_MERCHANT) {
            throw new BusinessException("该用户不是商家");
        }
        user.setLevel(level);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public void ban(Long userId, int banDays) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (user.getRole() == Constants.ROLE_ADMIN) {
            throw new BusinessException("不能封禁管理员账号");
        }
        // 永久封禁：banDays=-1
        if (banDays == -1) {
            user.setStatus(Constants.USER_FOREVER_BAN);
            user.setBanUntil(null); // 永久封禁不需要到期时间
        } else {
            if (banDays <= 0) {
                throw new BusinessException("封禁天数必须大于0，永久封禁请传-1");
            }
            user.setStatus(Constants.USER_BANNED);
            user.setBanUntil(LocalDateTime.now().plusDays(banDays));
        }
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public void unban(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (user.getStatus() == Constants.USER_FOREVER_BAN) {
            throw new BusinessException("永久封禁账号无法解禁");
        }
        // 关店、审核中，禁止解禁
        if (user.getStatus() == Constants.USER_CLOSED || user.getStatus() == Constants.USER_WAIT_AUDIT) {
            throw new BusinessException("关店或者审核中的账号不支持解禁");
        }
        // 不是封禁状态，禁止解禁
        if (user.getStatus() != Constants.USER_BANNED) {
            throw new BusinessException("该用户不在封禁状态，无需解禁");
        }
        user.setStatus(Constants.USER_NORMAL);
        user.setBanUntil(null);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public void closeShop(Long userId) {
        User seller = userMapper.selectById(userId);
        if (seller == null || seller.getRole() != Constants.ROLE_MERCHANT) {
            throw new BusinessException("该用户不是商家");
        }
        // 不能对封禁、关店中的账号重复关店
        if (seller.getStatus() == Constants.USER_BANNED || seller.getStatus() == Constants.USER_CLOSED) {
            throw new BusinessException("账号已封禁或已经关店，无需重复关店");
        }
        // 把商家状态设置为关店
        seller.setStatus(Constants.USER_CLOSED);
        seller.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(seller);

        List<Product> list = productMapper.selectList(new QueryWrapper<Product>()
                .eq("seller_id", userId).eq("status", Constants.PRODUCT_ON_SALE));
        for (Product product : list) {
            product.setStatus(Constants.PRODUCT_OFF_SHELF);
            product.setUpdateTime(LocalDateTime.now());
            productMapper.updateById(product);
        }
    }

    @Override
    @Transactional
    public void openShop(Long userId) {
        User seller = userMapper.selectById(userId);
        if (seller == null || seller.getRole() != Constants.ROLE_MERCHANT) {
            throw new BusinessException("该用户不是商家");
        }
        // 只有关店状态才能恢复开店
        if (seller.getStatus() != Constants.USER_CLOSED) {
            throw new BusinessException("店铺未关店，无需恢复开店");
        }
        // 修改账号状态为正常
        seller.setStatus(Constants.USER_NORMAL);
        seller.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(seller);

        // ========= 这里会把商家所有下架商品全部上架；如果以后想要改成只上架关店那次自动下架的商品，需要额外标记字段 =========
        // 上架状态是下架，并且是该商家的商品
        List<Product> list = productMapper.selectList(new QueryWrapper<Product>()
                .eq("seller_id", userId)
                .eq("status", Constants.PRODUCT_OFF_SHELF));
        for (Product product : list) {
            product.setStatus(Constants.PRODUCT_ON_SALE);
            product.setUpdateTime(LocalDateTime.now());
            productMapper.updateById(product);
        }
    }

    @Override
    public void setBanner(Long productId, boolean banner) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        // 待审核、已下架商品也可以预先设置轮播推荐位，商品上架后才会在首页展示
        product.setBanner(banner ? 1 : 0);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
    }

    @Override
    public List<Map<String, Object>> productList(String keyword) {
        QueryWrapper<Product> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like("name", keyword.trim());
        }
        wrapper.orderByDesc("create_time");
        List<Product> list = productMapper.selectList(wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Product p : list) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", p.getId());
            map.put("name", p.getName());
            map.put("price", p.getPrice());
            map.put("stock", p.getStock());
            map.put("status", p.getStatus());
            map.put("banner", p.getBanner());
            User seller = userMapper.selectById(p.getSellerId());
            map.put("shopName", seller == null ? "" : seller.getShopName());
            List<ProductImage> images = productImageMapper.selectList(
                    new QueryWrapper<ProductImage>().eq("product_id", p.getId()).orderByAsc("id"));
            map.put("image", images.isEmpty() ? "" : images.get(0).getUrl());
            rows.add(map);
        }
        return rows;
    }

    @Override
    public void addBlacklist(Long blockerId, Long blockedUserId) {
        if (blockerId != 0) {
            User blocker = userMapper.selectById(blockerId);
            if (blocker == null || blocker.getRole() != Constants.ROLE_MERCHANT) {
                throw new BusinessException("只有商家或平台可以拉黑用户");
            }
        }
        User blocked = userMapper.selectById(blockedUserId);
        if (blocked == null || blocked.getRole() == Constants.ROLE_ADMIN) {
            throw new BusinessException("不能拉黑管理员");
        }
        Long exist = blacklistMapper.selectCount(new QueryWrapper<Blacklist>()
                .eq("blocker_id", blockerId).eq("blocked_user_id", blockedUserId));
        if (exist > 0) {
            throw new BusinessException("该用户已在拉黑名单中");
        }
        Blacklist item = new Blacklist();
        item.setBlockerId(blockerId);
        item.setBlockedUserId(blockedUserId);
        item.setCreateTime(LocalDateTime.now());
        blacklistMapper.insert(item);
    }

    @Override
    public void removeBlacklist(Long blockerId, Long blockedUserId) {
        blacklistMapper.delete(new QueryWrapper<Blacklist>()
                .eq("blocker_id", blockerId).eq("blocked_user_id", blockedUserId));
    }

    @Override
    public List<Map<String, Object>> blacklist() {
        List<Blacklist> list = blacklistMapper.selectList(
                new QueryWrapper<Blacklist>().orderByDesc("create_time"));
        return list.stream().map(b -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", b.getId());
            map.put("blockerId", b.getBlockerId());
            User blocked = userMapper.selectById(b.getBlockedUserId());
            map.put("blockedUserId", b.getBlockedUserId());
            map.put("blockedName", blocked == null ? "已删除" : blocked.getUsername());
            map.put("createTime", b.getCreateTime());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> map = new HashMap<>();
        map.put("userCount", userMapper.selectCount(new QueryWrapper<User>()
                .ne("role", Constants.ROLE_ADMIN)));
        map.put("merchantCount", userMapper.selectCount(new QueryWrapper<User>()
                .eq("role", Constants.ROLE_MERCHANT)));
        map.put("waitAuditUser", userMapper.selectCount(new QueryWrapper<User>()
                .eq("status", Constants.USER_WAIT_AUDIT)));
        map.put("waitAuditProduct", productMapper.selectCount(new QueryWrapper<Product>()
                .eq("status", Constants.PRODUCT_WAIT_AUDIT)));
        map.put("productCount", productMapper.selectCount(new QueryWrapper<>()));
        map.put("orderCount", orderMapper.selectCount(new QueryWrapper<>()));
        return map;
    }
}
