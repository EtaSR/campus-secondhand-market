package com.campus.market.common;

/**
 * 系统常量定义
 */
public class Constants {

    /** 用户角色 */
    public static final int ROLE_USER = 0;
    public static final int ROLE_MERCHANT = 1;
    public static final int ROLE_ADMIN = 2;

    /** 用户状态 */
    public static final int USER_WAIT_AUDIT = 0;
    public static final int USER_NORMAL = 1;
    public static final int USER_BANNED = 2;
    public static final int USER_FOREVER_BAN = 3;
    public static final int USER_CLOSED = 4;

    /** 商品状态 */
    public static final int PRODUCT_WAIT_AUDIT = 0;
    public static final int PRODUCT_ON_SALE = 1;
    public static final int PRODUCT_OFF_SHELF = 2;
    public static final int PRODUCT_SOLD_OUT = 3;

    /** 订单状态 */
    public static final int ORDER_WAIT_SHIP = 4;      // 待发货，下单后的初始状态
    public static final int ORDER_WAIT_RECEIVE = 0;   // 待收货，商家发货后进入
    public static final int ORDER_FINISHED = 1;
    public static final int ORDER_RETURN_APPLYING = 2;
    public static final int ORDER_RETURNED = 3;

    /** 钱包流水类型 */
    public static final int LOG_RECHARGE = 1;
    public static final int LOG_PAY = 2;
    public static final int LOG_SETTLE = 3;
    public static final int LOG_REFUND = 4;
    public static final int LOG_FEE = 5;

    /** 确认收货时限，超过 7 天自动确认 */
    public static final int AUTO_CONFIRM_DAYS = 7;

    /** 申请退货时限，确认收货后 24 小时内 */
    public static final int RETURN_LIMIT_HOURS = 24;

    /** 积分规则，1 元积 1 分，每 100 分抵 1 元 */
    public static final int POINTS_PER_YUAN = 1;
    public static final int POINTS_PER_DOLLAR_OFF = 100;

    /** 商家等级对应手续费率 */
    public static final java.math.BigDecimal[] LEVEL_RATES = {
            new java.math.BigDecimal("0.000"),
            new java.math.BigDecimal("0.001"),
            new java.math.BigDecimal("0.002"),
            new java.math.BigDecimal("0.005"),
            new java.math.BigDecimal("0.0075"),
            new java.math.BigDecimal("0.010")
    };
}
