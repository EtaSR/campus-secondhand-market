package com.campus.market.controller;

import com.campus.market.common.Result;
import com.campus.market.dto.OrderForm;
import com.campus.market.dto.ReviewForm;
import com.campus.market.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 订单控制器
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController extends BaseController {

    @Autowired
    private OrderService orderService;

    /**
     * 下单
     * 商品详情页直接购买传 productId 与 quantity
     * 购物车一键下单传 cartIds，usePoints 控制是否使用积分抵扣
     */
    @PostMapping
    public Result<Map<String, Object>> place(@RequestBody OrderForm form) {
        return Result.ok(orderService.placeOrder(currentUserId(), form));
    }

    /**
     * 订单列表
     * role 为 buyer 查我买到的，为 seller 查我卖出的
     */
    @GetMapping
    public Result<List<Map<String, Object>>> list(@RequestParam(required = false, defaultValue = "buyer") String role) {
        return Result.ok(orderService.myOrders(currentUserId(), "buyer".equals(role)));
    }

    /** 商家发货，发货后订单进入待收货，开始 7 天自动确认收货计时 */
    @PostMapping("/{id}/ship")
    public Result<Void> ship(@PathVariable Long id) {
        requireMerchant();
        orderService.ship(currentUserId(), id);
        return Result.ok();
    }

    /** 买家确认收货，触发货款结算 */
    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirmReceive(currentUserId(), id);
        return Result.ok();
    }

    /** 买家申请退货，限确认收货后 24 小时内 */
    @PostMapping("/{id}/return")
    public Result<Void> applyReturn(@PathVariable Long id) {
        orderService.applyReturn(currentUserId(), id);
        return Result.ok();
    }

    /** 商家审核退货 */
    @PostMapping("/{id}/return/handle")
    public Result<Void> handleReturn(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireMerchant();
        boolean agree = Boolean.parseBoolean(String.valueOf(body.get("agree")));
        orderService.handleReturn(currentUserId(), id, agree);
        return Result.ok();
    }

    /** 买家评价 */
    @PostMapping("/review")
    public Result<Void> review(@RequestBody ReviewForm form) {
        orderService.review(currentUserId(), form);
        return Result.ok();
    }

    /** 商家评价买家，结果转换为买家的商家好评率 */
    @PostMapping("/buyer-review")
    public Result<Void> reviewBuyer(@RequestBody com.campus.market.dto.BuyerReviewForm form) {
        requireMerchant();
        orderService.reviewBuyer(currentUserId(), form);
        return Result.ok();
    }
}
