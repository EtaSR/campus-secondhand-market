package com.campus.market.service;

import com.campus.market.dto.OrderForm;
import com.campus.market.dto.ReviewForm;

import java.util.List;
import java.util.Map;

public interface OrderService {

    /** 下单，支持购物车一键下单与单品直接购买，事务内完成扣款与库存锁定 */
    Map<String, Object> placeOrder(Long buyerId, OrderForm form);

    /** 我的订单列表，buyer 为 true 查买家订单，否则查卖家相关订单 */
    List<Map<String, Object>> myOrders(Long userId, boolean buyer);

    /** 商家发货，订单由待发货转为待收货，并开始 7 天自动确认计时 */
    void ship(Long sellerId, Long orderId);

    /** 买家确认收货，触发货款结算，扣除手续费后入账卖家钱包 */
    void confirmReceive(Long buyerId, Long orderId);

    /** 买家申请退货，需在确认收货后 24 小时内 */
    void applyReturn(Long buyerId, Long orderId);

    /** 商家审核退货，agree 为 true 时退款并回补库存 */
    void handleReturn(Long sellerId, Long orderId, boolean agree);

    /** 买家评价，包含商品五星评分与服务态度评分 */
    void review(Long buyerId, ReviewForm form);

    /** 商家评价买家，评价结果转换为买家的商家好评率 */
    void reviewBuyer(Long sellerId, com.campus.market.dto.BuyerReviewForm form);

    /** 定时任务，自动确认超过 7 天未确认的订单 */
    void autoConfirm();
}
