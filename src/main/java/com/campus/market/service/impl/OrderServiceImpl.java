package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.Constants;
import com.campus.market.dto.OrderForm;
import com.campus.market.dto.ReviewForm;
import com.campus.market.entity.*;
import com.campus.market.mapper.*;
import com.campus.market.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单服务实现
 * 下单流程在同一事务内完成库存扣减、钱包扣款、订单创建
 * 购物车一键下单时按卖家拆分为多个订单，便于退货时按商家审核
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderItemMapper orderItemMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private CartMapper cartMapper;
    @Autowired
    private ReviewMapper reviewMapper;
    @Autowired
    private BlacklistMapper blacklistMapper;
    @Autowired
    private WalletLogMapper walletLogMapper;
    @Autowired
    private ProductImageMapper productImageMapper;
    @Autowired
    private BuyerReviewMapper buyerReviewMapper;

    @Override
    @Transactional
    public Map<String, Object> placeOrder(Long buyerId, OrderForm form) {
        User buyer = checkBuyer(buyerId);

        // 组装购买条目，单品购买或购物车选中条目
        List<Map<String, Object>> items = buildItems(buyerId, form);

        // 按卖家分组，每个卖家生成一个订单
        Map<Long, List<Map<String, Object>>> bySeller = items.stream()
                .collect(Collectors.groupingBy(i -> (Long) i.get("sellerId"), LinkedHashMap::new, Collectors.toList()));

        // 计算全部商品总金额
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> item : items) {
            BigDecimal price = (BigDecimal) item.get("price");
            Integer quantity = (Integer) item.get("quantity");
            total = total.add(price.multiply(BigDecimal.valueOf(quantity)));
        }

        // 积分抵扣，每 100 积分抵 1 元
        BigDecimal pointsAmount = BigDecimal.ZERO;
        int pointsUsed = 0;
        if (Boolean.TRUE.equals(form.usePoints) && buyer.getPoints() >= Constants.POINTS_PER_DOLLAR_OFF) {
            int maxPoints = buyer.getPoints() / Constants.POINTS_PER_DOLLAR_OFF * Constants.POINTS_PER_DOLLAR_OFF;
            pointsAmount = BigDecimal.valueOf(maxPoints).divide(BigDecimal.valueOf(100));
            if (pointsAmount.compareTo(total) > 0) {
                pointsAmount = total;
            }
            pointsUsed = pointsAmount.multiply(BigDecimal.valueOf(100)).intValue();
        }
        BigDecimal payAmount = total.subtract(pointsAmount);

        if (buyer.getBalance().compareTo(payAmount) < 0) {
            throw new BusinessException("钱包余额不足，当前余额 " + buyer.getBalance() + " 元，还需充值 " +
                    payAmount.subtract(buyer.getBalance()) + " 元");
        }

        // 扣减买家余额与积分
        buyer.setBalance(buyer.getBalance().subtract(payAmount));
        buyer.setPoints(buyer.getPoints() - pointsUsed);
        userMapper.updateById(buyer);
        if (payAmount.compareTo(BigDecimal.ZERO) > 0) {
            walletLog(buyer.getId(), Constants.LOG_PAY, payAmount.negate(), buyer.getBalance(), null, "购物消费");
        }

        List<Map<String, Object>> orderViews = new ArrayList<>();
        for (Map.Entry<Long, List<Map<String, Object>>> entry : bySeller.entrySet()) {
            Long sellerId = entry.getKey();
            List<Map<String, Object>> sellerItems = entry.getValue();

            BigDecimal sellerTotal = BigDecimal.ZERO;
            for (Map<String, Object> item : sellerItems) {
                BigDecimal price = (BigDecimal) item.get("price");
                Integer quantity = (Integer) item.get("quantity");
                sellerTotal = sellerTotal.add(price.multiply(BigDecimal.valueOf(quantity)));
            }
            // 积分按各订单金额比例分摊
            BigDecimal sellerPoints;
            if(total.compareTo(BigDecimal.ZERO) == 0){
                sellerPoints = BigDecimal.ZERO;
            }else{
                sellerPoints = pointsAmount.multiply(sellerTotal).divide(total, 2, BigDecimal.ROUND_HALF_UP);
            }


            // 创建订单，货款进入系统中间账户托管
            OrderInfo order = new OrderInfo();
            order.setOrderNo(generateOrderNo());
            order.setBuyerId(buyerId);
            order.setSellerId(sellerId);
            order.setTotalAmount(sellerTotal);
            order.setPointsAmount(sellerPoints);
            order.setPointsUsed(sellerPoints.multiply(BigDecimal.valueOf(100)).intValue());
            order.setPayAmount(sellerTotal.subtract(sellerPoints));
            order.setEscrowAmount(sellerTotal);
            order.setStatus(Constants.ORDER_WAIT_SHIP);
            // 未发货不开始计时，商家发货后再设置 7 天自动确认时间
            order.setAutoConfirmTime(null);
            order.setCreateTime(LocalDateTime.now());
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.insert(order);

            for (Map<String, Object> item : sellerItems) {
                OrderItem oi = new OrderItem();
                oi.setOrderId(order.getId());
                oi.setProductId((Long) item.get("productId"));
                oi.setSellerId(sellerId);
                oi.setProductName((String) item.get("name"));
                oi.setImage((String) item.get("image"));
                oi.setPrice((BigDecimal) item.get("price"));
                oi.setQuantity((Integer) item.get("quantity"));
                orderItemMapper.insert(oi);

                // 条件更新扣库存：库存不足或商品已不在售时更新失败，防止并发超卖
                int rows = productMapper.deductStock(oi.getProductId(), oi.getQuantity());
                if (rows == 0) {
                    Product product = productMapper.selectById(oi.getProductId());
                    throw new BusinessException("商品 " + (product == null ? "" : product.getName()) + " 库存不足");
                }
            } 

            Map<String, Object> view = new HashMap<>();
            view.put("orderId", order.getId());
            view.put("orderNo", order.getOrderNo());
            view.put("totalAmount", order.getTotalAmount());
            view.put("payAmount", order.getPayAmount());
            view.put("sellerId", sellerId);
            view.put("items", sellerItems);
            orderViews.add(view);
        }

        // 清理购物车中已下单的条目
        if (form.cartIds != null && !form.cartIds.isEmpty()) {
            for (Long cartId : form.cartIds) {
                cartMapper.deleteById(cartId);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalAmount", total);
        result.put("pointsAmount", pointsAmount);
        result.put("payAmount", payAmount);
        result.put("balance", buyer.getBalance());
        result.put("orders", orderViews);
        return result;
    }

    @Override
    public List<Map<String, Object>> myOrders(Long userId, boolean buyer) {
        QueryWrapper<OrderInfo> wrapper = new QueryWrapper<>();
        if (buyer) {
            wrapper.eq("buyer_id", userId);
        } else {
            wrapper.eq("seller_id", userId);
        }
        wrapper.orderByDesc("create_time");
        List<OrderInfo> orders = orderMapper.selectList(wrapper);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (OrderInfo order : orders) {
            rows.add(toOrderView(order, userId));
        }
        return rows;
    }

    @Override
    @Transactional
    public void ship(Long sellerId, Long orderId) {
        OrderInfo order = checkOrder(orderId);
        if (!order.getSellerId().equals(sellerId)) {
            throw new BusinessException("只能给自己的订单发货");
        }
        if (order.getStatus() != Constants.ORDER_WAIT_SHIP) {
            throw new BusinessException("当前订单状态不支持发货");
        }
        order.setStatus(Constants.ORDER_WAIT_RECEIVE);
        // 发货后才开始计算 7 天自动确认收货
        order.setAutoConfirmTime(LocalDateTime.now().plusDays(Constants.AUTO_CONFIRM_DAYS));
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    @Override
    @Transactional
    public void confirmReceive(Long buyerId, Long orderId) {
        OrderInfo order = checkOrder(orderId);
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BusinessException("只能确认自己的订单");
        }
        if (order.getStatus() != Constants.ORDER_WAIT_RECEIVE) {
            throw new BusinessException("当前订单状态不支持确认收货");
        }
        settle(order);
    }

    @Override
    public void applyReturn(Long buyerId, Long orderId) {
        OrderInfo order = checkOrder(orderId);
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BusinessException("只能操作自己的订单");
        }
        if (order.getStatus() != Constants.ORDER_FINISHED) {
            throw new BusinessException("只有已完成结算的订单可以申请退货");
        }
        if (order.getConfirmTime() == null ||
                order.getConfirmTime().plusHours(Constants.RETURN_LIMIT_HOURS).isBefore(LocalDateTime.now())) {
            throw new BusinessException("已超过确认收货后 24 小时，不能申请退货");
        }
        order.setStatus(Constants.ORDER_RETURN_APPLYING);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    @Override
    @Transactional
    public void handleReturn(Long sellerId, Long orderId, boolean agree) {
        OrderInfo order = checkOrder(orderId);
        if (!order.getSellerId().equals(sellerId)) {
            throw new BusinessException("只能处理自己店铺的退货申请");
        }
        if (order.getStatus() != Constants.ORDER_RETURN_APPLYING) {
            throw new BusinessException("该订单没有待处理的退货申请");
        }
        if (!agree) {
            // 拒绝退货，订单恢复已完成状态
            order.setStatus(Constants.ORDER_FINISHED);
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
            return;
        }

        User buyer = userMapper.selectById(order.getBuyerId());
        // 退回买家货款
        buyer.setBalance(buyer.getBalance().add(order.getPayAmount()));
        // 返还用户下单抵扣出去的积分
        buyer.setPoints(buyer.getPoints() + order.getPointsUsed());
        // 扣回奖励积分
        int awardPoints = order.getOrderAwardPoints() == null ? 0 : order.getOrderAwardPoints();
        if (awardPoints > 0) {
            buyer.setPoints(buyer.getPoints() - awardPoints);
            if (buyer.getPoints() < 0) {
                buyer.setPoints(0);
            }
        }
        userMapper.updateById(buyer);
        walletLog(buyer.getId(), Constants.LOG_REFUND, order.getPayAmount(), buyer.getBalance(), order.getId(), "退货退款");

        User seller = userMapper.selectById(order.getSellerId());
        BigDecimal fee = feeOf(seller, order.getTotalAmount());
        BigDecimal sellerIncome = order.getTotalAmount().subtract(fee);
        seller.setBalance(seller.getBalance().subtract(sellerIncome));
        userMapper.updateById(seller);
        walletLog(seller.getId(), Constants.LOG_SETTLE, sellerIncome.negate(), seller.getBalance(), order.getId(), "退货扣回货款");

        List<OrderItem> items = orderItemMapper.selectList(
                new QueryWrapper<OrderItem>().eq("order_id", orderId));
        for (OrderItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            if (product != null) {
                product.setStock(product.getStock() + item.getQuantity());
                product.setSold(Math.max(0, product.getSold() - item.getQuantity()));
                if (product.getStatus() == Constants.PRODUCT_SOLD_OUT && product.getStock() > 0) {
                    product.setStatus(Constants.PRODUCT_ON_SALE);
                }
                product.setUpdateTime(LocalDateTime.now());
                productMapper.updateById(product);
            }
        }

        order.setStatus(Constants.ORDER_RETURNED);
        order.setEscrowAmount(BigDecimal.ZERO);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    @Override
    @Transactional
    public void review(Long buyerId, ReviewForm form) {
        OrderInfo order = checkOrder(form.orderId);
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BusinessException("只能评价自己的订单");
        }
        if (order.getStatus() != Constants.ORDER_FINISHED) {
            throw new BusinessException("订单完成后才能评价");
        }
        Long exist = reviewMapper.selectCount(new QueryWrapper<Review>().eq("order_id", order.getId()));
        if (exist > 0) {
            throw new BusinessException("该订单已评价过");
        }
        if (form.productRating == null || form.productRating < 1 || form.productRating > 5) {
            throw new BusinessException("商品评分必须为 1 到 5 星");
        }
        if (form.serviceRating == null || form.serviceRating < 1 || form.serviceRating > 5) {
            throw new BusinessException("服务态度评分必须为 1 到 5 星");
        }

        List<OrderItem> items = orderItemMapper.selectList(
                new QueryWrapper<OrderItem>().eq("order_id", order.getId()));
        for (OrderItem item : items) {
            Review review = new Review();
            review.setOrderId(order.getId());
            review.setProductId(item.getProductId());
            review.setBuyerId(buyerId);
            review.setSellerId(order.getSellerId());
            review.setProductRating(form.productRating);
            review.setServiceRating(form.serviceRating);
            review.setContent(form.content);
            review.setImgUrl(form.imgUrl);
            review.setCreateTime(LocalDateTime.now());
            reviewMapper.insert(review);
        }
    }

    @Override
    @Transactional
    public void reviewBuyer(Long sellerId, com.campus.market.dto.BuyerReviewForm form) {
        OrderInfo order = checkOrder(form.orderId);
        if (!order.getSellerId().equals(sellerId)) {
            throw new BusinessException("只能评价自己店铺的订单");
        }
        if (order.getStatus() != Constants.ORDER_FINISHED && order.getStatus() != Constants.ORDER_RETURNED) {
            throw new BusinessException("订单完成后才能评价买家");
        }
        Long exist = buyerReviewMapper.selectCount(new QueryWrapper<BuyerReview>().eq("order_id", order.getId()));
        if (exist > 0) {
            throw new BusinessException("该订单已评价过买家");
        }
        if (form.rating == null || form.rating < 1 || form.rating > 5) {
            throw new BusinessException("买家评分必须为 1 到 5 星");
        }
        BuyerReview buyerReview = new BuyerReview();
        buyerReview.setOrderId(order.getId());
        buyerReview.setSellerId(sellerId);
        buyerReview.setBuyerId(order.getBuyerId());
        buyerReview.setRating(form.rating);
        buyerReview.setContent(form.content);
        buyerReview.setCreateTime(LocalDateTime.now());
        buyerReviewMapper.insert(buyerReview);
    }

    /** 买家的商家好评率：4 星及以上评价占比 */
    private String buyerGoodRate(Long buyerId) {
        List<BuyerReview> list = buyerReviewMapper.selectList(
                new QueryWrapper<BuyerReview>().eq("buyer_id", buyerId));
        if (list.isEmpty()) {
            return "暂无";
        }
        long good = list.stream().filter(r -> r.getRating() >= 4).count();
        return Math.round(good * 1000.0 / list.size()) / 10.0 + "%";
    }

    /**
     * 每小时检查一次，把超过 7 天未确认的订单自动确认并结算
     */
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void autoConfirmTask() {
        List<OrderInfo> list = orderMapper.selectList(new QueryWrapper<OrderInfo>()
                .eq("status", Constants.ORDER_WAIT_RECEIVE)
                .lt("auto_confirm_time", LocalDateTime.now()));
        for (OrderInfo order : list) {
            log.info("订单 {} 超过 7 天未确认，系统自动确认收货", order.getOrderNo());
            settle(order);
        }
    }

    @Override
    public void autoConfirm() {
        autoConfirmTask();
    }

    /**
     * 确认收货结算：货款扣除手续费后入账卖家，买家按实付金额获得积分
     */
    private void settle(OrderInfo order) {
        User seller = userMapper.selectById(order.getSellerId());
        BigDecimal fee = feeOf(seller, order.getTotalAmount());
        BigDecimal income = order.getTotalAmount().subtract(fee);

        seller.setBalance(seller.getBalance().add(income));
        userMapper.updateById(seller);
        walletLog(seller.getId(), Constants.LOG_SETTLE, income, seller.getBalance(), order.getId(),
                "订单结算入账，手续费 " + fee + " 元");
        if (fee.compareTo(BigDecimal.ZERO) > 0) {
            walletLog(seller.getId(), Constants.LOG_FEE, fee.negate(), seller.getBalance(), order.getId(),
                    "交易手续费");
        }

        User buyer = userMapper.selectById(order.getBuyerId());
        // 1 元消费转 1 积分，退货时积分已退还
        int earn = order.getPayAmount().intValue();
        buyer.setPoints(buyer.getPoints() + earn);
        userMapper.updateById(buyer);

        order.setFeeAmount(fee);
        order.setOrderAwardPoints(earn);
        order.setStatus(Constants.ORDER_FINISHED);
        order.setConfirmTime(LocalDateTime.now());
        order.setEscrowAmount(BigDecimal.ZERO);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    /** 按卖家等级取手续费率 */
    private BigDecimal feeOf(User seller, BigDecimal amount) {
        int level = seller.getLevel() == null ? 0 : Math.min(5, Math.max(0, seller.getLevel()));
        BigDecimal rate = Constants.LEVEL_RATES[level];
        return amount.multiply(rate).setScale(2, BigDecimal.ROUND_HALF_UP);
    }

    private User checkBuyer(Long buyerId) {
        User buyer = userMapper.selectById(buyerId);
        if (buyer == null) {
            throw new BusinessException("用户不存在");
        }
        if (buyer.getStatus() != Constants.USER_NORMAL) {
            throw new BusinessException("账号状态异常");
        }
        // 平台拉黑检查
        Long platformBlocked = blacklistMapper.selectCount(new QueryWrapper<Blacklist>()
                .eq("blocker_id", 0).eq("blocked_user_id", buyerId));
        if (platformBlocked > 0) {
            throw new BusinessException("账号已被平台拉黑，不能购买商品");
        }
        return buyer;
    }

    private List<Map<String, Object>> buildItems(Long buyerId, OrderForm form) {
        List<Map<String, Object>> items = new ArrayList<>();
        if (form.productId != null) {
            items.add(loadItem(buyerId, form.productId, form.quantity));
        } else if (form.cartIds != null && !form.cartIds.isEmpty()) {
            for (Long cartId : form.cartIds) {
                CartItem cart = cartMapper.selectById(cartId);
                if (cart == null || !cart.getUserId().equals(buyerId)) {
                    throw new BusinessException("购物车条目不存在");
                }
                items.add(loadItem(buyerId, cart.getProductId(), cart.getQuantity()));
            }
        } else {
            throw new BusinessException("请选择要购买的商品");
        }
        return items;
    }

    private Map<String, Object> loadItem(Long buyerId, Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new BusinessException("购买数量必须大于 0");
        }
        Product product = productMapper.selectById(productId);
        if (product == null || product.getStatus() != Constants.PRODUCT_ON_SALE) {
            throw new BusinessException("商品不在售或已售罄");
        }
        if (product.getSellerId().equals(buyerId)) {
            throw new BusinessException("不能购买自己发布的商品");
        }
        if (product.getStock() < quantity) {
            throw new BusinessException("商品 " + product.getName() + " 库存不足");
        }
        User seller = userMapper.selectById(product.getSellerId());
        if (seller == null || seller.getStatus() != Constants.USER_NORMAL) {
            throw new BusinessException("卖家账号状态异常，商品暂不可购买");
        }
        // 商家拉黑检查
        Long blocked = blacklistMapper.selectCount(new QueryWrapper<Blacklist>()
                .eq("blocker_id", seller.getId()).eq("blocked_user_id", buyerId));
        if (blocked > 0) {
            throw new BusinessException("您已被商家 " + seller.getShopName() + " 拉黑，不能在该店铺购买");
        }

        String image = "";
        List<ProductImage> images = productImageMapper.selectList(
                new QueryWrapper<ProductImage>().eq("product_id", productId).orderByAsc("id"));
        if (!images.isEmpty()) {
            image = images.get(0).getUrl();
        }

        Map<String, Object> item = new HashMap<>();
        item.put("productId", productId);
        item.put("sellerId", product.getSellerId());
        item.put("name", product.getName());
        item.put("price", product.getPrice());
        item.put("quantity", quantity);
        item.put("image", image);
        return item;
    }

    private OrderInfo checkOrder(Long orderId) {
        OrderInfo order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    private Map<String, Object> toOrderView(OrderInfo order, Long userId) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("buyerId", order.getBuyerId());
        map.put("sellerId", order.getSellerId());
        map.put("totalAmount", order.getTotalAmount());
        map.put("pointsAmount", order.getPointsAmount());
        map.put("payAmount", order.getPayAmount());
        map.put("feeAmount", order.getFeeAmount());
        map.put("orderAwardPoints", order.getOrderAwardPoints());
        map.put("status", order.getStatus());
        map.put("confirmTime", order.getConfirmTime());
        map.put("autoConfirmTime", order.getAutoConfirmTime());
        map.put("createTime", order.getCreateTime());

        User buyer = userMapper.selectById(order.getBuyerId());
        map.put("buyerName", buyer == null ? "" : buyer.getUsername());
        map.put("buyerGoodRate", buyerGoodRate(order.getBuyerId()));
        Long buyerReviewed = buyerReviewMapper.selectCount(
                new QueryWrapper<BuyerReview>().eq("order_id", order.getId()));
        map.put("buyerReviewed", buyerReviewed > 0);
        User seller = userMapper.selectById(order.getSellerId());
        map.put("shopName", seller == null ? "" : seller.getShopName());

        List<OrderItem> items = orderItemMapper.selectList(
                new QueryWrapper<OrderItem>().eq("order_id", order.getId()));
        map.put("items", items);

        Long reviewed = reviewMapper.selectCount(new QueryWrapper<Review>().eq("order_id", order.getId()));
        map.put("reviewed", reviewed > 0);
        return map;
    }

    private void walletLog(Long userId, int type, BigDecimal amount, BigDecimal balanceAfter,
                           Long orderId, String remark) {
        WalletLog walletLog = new WalletLog();
        walletLog.setUserId(userId);
        walletLog.setType(type);
        walletLog.setAmount(amount);
        walletLog.setBalanceAfter(balanceAfter);
        walletLog.setOrderId(orderId);
        walletLog.setRemark(remark);
        walletLog.setCreateTime(LocalDateTime.now());
        walletLogMapper.insert(walletLog);
    }

    private String generateOrderNo() {
        return "CM" + System.currentTimeMillis() +
                String.format("%04d", new Random().nextInt(10000));
    }
}
