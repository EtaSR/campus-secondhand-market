package com.campus.market.dto;

import java.util.List;

/**
 * 下单请求
 * cartIds 为空且 productId 不为空时表示商品详情页直接购买，否则从购物车结算选中的条目
 * usePoints 为 true 时按每 100 积分抵 1 元计算最大可抵金额
 */
public class OrderForm {
    public Long productId;
    public Integer quantity;
    public List<Long> cartIds;
    public Boolean usePoints;
}
