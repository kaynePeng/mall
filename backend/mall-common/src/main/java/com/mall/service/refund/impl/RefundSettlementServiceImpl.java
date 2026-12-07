package com.mall.service.refund.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.CouponStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.GoodsSku;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.order.OrderPromotion;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.marketing.SeckillActivityMapper;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.order.OrderPromotionMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.notify.SubscribeMessageService;
import com.mall.service.member.MemberLevelService;
import com.mall.service.points.PointsService;
import com.mall.service.refund.RefundSettlementService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 退款结算实现：两条入口（后台登记 / 微信回调）共用同一段账务，避免退重或退漏。
 */
@Service
@RequiredArgsConstructor
public class RefundSettlementServiceImpl implements RefundSettlementService {

    private static final Logger log = LoggerFactory.getLogger(RefundSettlementServiceImpl.class);
    /** 允许结算的状态：审核通过（仅退款）、已退货、退款处理中 */
    private static final Set<String> SETTLEABLE = Set.of(
            AfterSaleStatus.APPROVED.getCode(),
            AfterSaleStatus.RETURNED.getCode(),
            AfterSaleStatus.REFUNDING.getCode());

    private final AfterSaleMapper afterSaleMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final GoodsMapper goodsMapper;
    private final UserCouponMapper userCouponMapper;
    private final OrderPromotionMapper orderPromotionMapper;
    private final SeckillActivityMapper seckillActivityMapper;
    private final PointsService pointsService;
    private final MemberLevelService memberLevelService;
    private final SubscribeMessageService subscribeMessageService;

    @Override
    public int refundableAmount(AfterSale afterSale, Order order) {
        int payAmount = order.getPayAmount() == null ? 0 : order.getPayAmount();
        int refunded = order.getRefundedAmount() == null ? 0 : order.getRefundedAmount();
        int apply = afterSale.getAmount() == null ? 0 : afterSale.getAmount();
        return Math.max(0, Math.min(apply, payAmount - refunded));
    }

    @Transactional
    public void complete(Long afterSaleId, String remark) {
        AfterSale afterSale = afterSaleMapper.selectById(afterSaleId);
        if (afterSale == null) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        // 微信重复回调、后台重复点击都落在这里，已退款直接返回
        if (AfterSaleStatus.REFUNDED.getCode().equals(afterSale.getStatus())) {
            return;
        }
        if (!SETTLEABLE.contains(afterSale.getStatus())) {
            log.warn("售后单状态不允许退款结算 id={} status={}", afterSaleId, afterSale.getStatus());
            return;
        }
        Order order = orderMapper.selectById(afterSale.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        int amount = refundableAmount(afterSale, order);

        afterSale.setStatus(AfterSaleStatus.REFUNDED.getCode());
        afterSale.setRefundTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);

        boolean fullRefund = settleOrder(order, afterSale, amount);
        restoreBenefits(order, afterSale, amount, fullRefund);
        // 通知用退款后的订单与本次退款金额，发送失败不影响退款结果
        subscribeMessageService.orderRefunded(afterSale, order);
    }

    @Override
    @Transactional
    public boolean completeByRefundNo(String refundNo, String refundId) {
        AfterSale afterSale = afterSaleMapper.selectOne(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getRefundNo, refundNo).last("limit 1"));
        if (afterSale == null) {
            log.warn("退款回调找不到售后单 refundNo={}", refundNo);
            return false;
        }
        if (refundId != null && !refundId.isBlank()) {
            afterSale.setRefundId(refundId);
            afterSaleMapper.updateById(afterSale);
        }
        complete(afterSale.getId(), null);
        return true;
    }

    @Override
    @Transactional
    public void failByRefundNo(String refundNo, String reason) {
        AfterSale afterSale = afterSaleMapper.selectOne(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getRefundNo, refundNo).last("limit 1"));
        if (afterSale == null || !AfterSaleStatus.REFUNDING.getCode().equals(afterSale.getStatus())) {
            return;
        }
        // 原路退回失败：回到可再次操作的状态，由运营决定重试还是线下退
        String backTo = "refund_only".equals(afterSale.getType())
                ? AfterSaleStatus.APPROVED.getCode() : AfterSaleStatus.RETURNED.getCode();
        afterSale.setStatus(backTo);
        afterSale.setAuditRemark(reason);
        afterSaleMapper.updateById(afterSale);
        log.warn("微信退款失败，售后单回退 refundNo={} status={} reason={}", refundNo, backTo, reason);
    }

    /** 累计订单与订单行退款；整单退完关单。返回是否已整单退完 */
    private boolean settleOrder(Order order, AfterSale afterSale, int amount) {
        int payAmount = order.getPayAmount() == null ? 0 : order.getPayAmount();
        // 行退款只覆盖商品实付，运费不在行里；商品全部退完时运费一并退回，累计退到应付即整单退完
        int freight = order.getFreightAmount() == null ? 0 : order.getFreightAmount();
        int goodsPay = Math.max(0, payAmount - freight);
        int refunded = order.getRefundedAmount() == null ? 0 : order.getRefundedAmount();
        int goodsRefunded = Math.min(goodsPay, refunded + amount);
        boolean fullRefund = goodsRefunded >= goodsPay;
        order.setRefundedAmount(fullRefund ? payAmount : Math.min(payAmount, refunded + amount));
        if (fullRefund && !OrderStatus.CLOSED.getCode().equals(order.getStatus())) {
            order.setStatus(OrderStatus.CLOSED.getCode());
            order.setCloseTime(LocalDateTime.now());
        }
        orderMapper.updateById(order);

        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            if (item != null) {
                item.setRefundedAmount((item.getRefundedAmount() == null ? 0 : item.getRefundedAmount()) + amount);
                orderItemMapper.updateById(item);
            }
        }
        return fullRefund;
    }

    /**
     * 退款后归还/扣回权益：券只在整单退完时放回（本身过期则置为已过期）、下单抵扣的积分按退款占比退回、
     * 支付时赠送的积分与成长值按退款占比扣回（等级不即时下调、由每月结算重算），秒杀库存按退货数量回补。
     */
    private void restoreBenefits(Order order, AfterSale afterSale, int amount, boolean fullRefund) {
        int payAmount = order.getPayAmount() == null ? 0 : order.getPayAmount();
        if (fullRefund) {
            UserCoupon coupon = userCouponMapper.selectOne(new LambdaQueryWrapper<UserCoupon>()
                    .eq(UserCoupon::getOrderId, order.getId())
                    .eq(UserCoupon::getStatus, CouponStatus.USED.getCode())
                    .last("limit 1"));
            if (coupon != null) {
                boolean expired = coupon.getEndTime() != null && coupon.getEndTime().isBefore(LocalDateTime.now());
                coupon.setStatus(expired ? CouponStatus.EXPIRED.getCode() : CouponStatus.VALID.getCode());
                coupon.setOrderId(null);
                userCouponMapper.updateById(coupon);
            }
        }

        // 赠送积分/成长值与 order_promotions 无关，没参与活动的单也要扣回
        int earned = pointsService.earned(order.getUserId(), order.getId());
        pointsService.revoke(order.getUserId(), prorate(earned, amount, payAmount, fullRefund),
                order.getId(), "订单退款扣回赠送积分");
        memberLevelService.revokeGrowth(order.getUserId(),
                prorate(memberLevelService.growthForPayment(payAmount), amount, payAmount, fullRefund));

        OrderPromotion promotion = orderPromotionMapper.selectOne(new LambdaQueryWrapper<OrderPromotion>()
                .eq(OrderPromotion::getOrderId, order.getId()).last("limit 1"));
        if (promotion == null) {
            return;
        }
        if (promotion.getPointsUsed() != null && promotion.getPointsUsed() > 0) {
            pointsService.refund(order.getUserId(),
                    prorate(promotion.getPointsUsed(), amount, payAmount, fullRefund),
                    order.getId(), "订单退款退回抵扣积分");
        }
        if (promotion.getSeckillId() != null) {
            int qty = refundItems(afterSale).stream()
                    .mapToInt(item -> item.getQuantity() == null ? 0 : item.getQuantity())
                    .sum();
            if (qty > 0) {
                seckillActivityMapper.restoreStock(promotion.getSeckillId(), qty);
            }
        }
    }

    /** 按退款金额占订单实付的比例折算；整单退直接用全额，避免四舍五入留尾差 */
    private static int prorate(int base, int amount, int payAmount, boolean fullRefund) {
        if (base <= 0 || amount <= 0) {
            return 0;
        }
        if (fullRefund || payAmount <= 0) {
            return base;
        }
        return (int) Math.min(base, Math.round((double) base * amount / payAmount));
    }

    /** 本次售后涉及的订单行：按行售后只取该行，整单售后取全部行 */
    private List<OrderItem> refundItems(AfterSale afterSale) {
        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            return item == null ? List.of() : List.of(item);
        }
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, afterSale.getOrderId()));
    }
}