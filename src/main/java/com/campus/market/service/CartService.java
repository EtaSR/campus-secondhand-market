package com.campus.market.service;

import java.util.List;
import java.util.Map;

public interface CartService {

    /** 加入购物车 */
    void add(Long userId, Long productId, int quantity);

    /** 购物车列表，附带商品与卖家信息 */
    List<Map<String, Object>> list(Long userId);

    /** 修改数量 */
    void updateQuantity(Long userId, Long cartId, int quantity);

    /** 删除条目 */
    void remove(Long userId, Long cartId);
}
