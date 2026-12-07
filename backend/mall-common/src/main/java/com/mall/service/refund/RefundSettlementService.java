package com.mall.service.refund;

import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;

/**
 * 退款结算：订单累计退款、订单行退款、权益回退、订阅消息都只在这里做一次。
 * 后台手工登记与微信退款回调都调它，避免两条路径各写一套。
 */
public interface RefundSettlementService {

    /**
     * 本次应退金额（分）：不超过申请金额，也不超过订单剩余可退；
     * 商品实付退完的那一笔把运费一并退回，部分退款不退运费。
     */
    int refundableAmount(AfterSale afterSale, Order order);

    /**
     * 退款成功落库：售后单置 refunded、累计订单与订单行退款、整单退完则关单，并回退券/积分/成长值。
     * 状态用条件 UPDATE 抢占，已经是 refunded 或已被别的请求结算过时直接返回，保证微信重复回调和并发点击幂等。
     */
    void complete(Long afterSaleId, String remark);

    /** 微信退款回调：按商户退款单号结算，找不到售后单返回 false */
    boolean completeByRefundNo(String refundNo, String refundId);

    /** 微信退款失败：refunding 回退到审核通过 / 已退货，并记录失败原因 */
    void failByRefundNo(String refundNo, String reason);
}