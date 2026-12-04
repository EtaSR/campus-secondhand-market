package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单表
 * status 4 待发货（下单初始） 0 待收货（商家已发货） 1 已完成货款已结算 2 退货申请中 3 退货完成已退款
 * escrowAmount 托管在系统中间账户中的货款金额，确认收货后结算给卖家
 * autoConfirmTime 自动确认收货时间，为确认收货截止时间
 */
@TableName("orders")
public class OrderInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long buyerId;
    private Long sellerId;
    private BigDecimal totalAmount;   // 商品总金额
    private Integer pointsUsed;       // 使用的积分数
    private BigDecimal pointsAmount;  // 积分抵扣金额
    private BigDecimal payAmount;     // 买家实付金额
    private BigDecimal feeAmount;
    private BigDecimal escrowAmount;  // 托管金额
    private Integer status;
    private Integer orderAwardPoints;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime confirmTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime autoConfirmTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getBuyerId() { return buyerId; }
    public void setBuyerId(Long buyerId) { this.buyerId = buyerId; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public Integer getPointsUsed() { return pointsUsed; }
    public void setPointsUsed(Integer pointsUsed) { this.pointsUsed = pointsUsed; }
    public BigDecimal getPointsAmount() { return pointsAmount; }
    public void setPointsAmount(BigDecimal pointsAmount) { this.pointsAmount = pointsAmount; }
    public BigDecimal getPayAmount() { return payAmount; }
    public Integer getOrderAwardPoints() { return orderAwardPoints; }
    public void setOrderAwardPoints(Integer orderAwardPoints) { this.orderAwardPoints = orderAwardPoints; }
    public BigDecimal getFeeAmount() { return feeAmount; }
    public void setFeeAmount(BigDecimal feeAmount) { this.feeAmount = feeAmount; }
    public void setPayAmount(BigDecimal payAmount) { this.payAmount = payAmount; }
    public BigDecimal getEscrowAmount() { return escrowAmount; }
    public void setEscrowAmount(BigDecimal escrowAmount) { this.escrowAmount = escrowAmount; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getConfirmTime() { return confirmTime; }
    public void setConfirmTime(LocalDateTime confirmTime) { this.confirmTime = confirmTime; }
    public LocalDateTime getAutoConfirmTime() { return autoConfirmTime; }
    public void setAutoConfirmTime(LocalDateTime autoConfirmTime) { this.autoConfirmTime = autoConfirmTime; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
