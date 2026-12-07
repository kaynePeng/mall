package com.mall.service.refund.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.order.OrderPromotion;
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

    /**
     * 本次应退金额：不超过申请金额，也不超过订单剩余可退。
     * 已减免的钱（扣磨损、不退运费）不会再退，所以剩余额度要把它一起扣掉。
     * 商品实付退完的那一笔把运费一起退（apply 是按行的商品金额，不含运费；整单售后本身就含运费，加了也封顶在剩余可退）。
     */
    @Override
    public int refundableAmount(AfterSale afterSale, Order order) {
        int payAmount = nz(order.getPayAmount());
        int refunded = nz(order.getRefundedAmount());
        int waived = nz(order.getWaivedAmount());
        int freight = nz(order.getFreightAmount());
        int apply = nz(afterSale.getAmount());
        int remaining = Math.max(0, payAmount - refunded - waived);
        int amount = Math.min(apply, remaining);
        int goodsRemaining = Math.max(0, payAmount - freight - refunded - waived);
        if (amount > 0 && amount >= goodsRemaining) {
            amount = Math.min(amount + freight, remaining);
        }
        return Math.max(0, amount);
    }

    @Transactional
    public void complete(Long afterSaleId, String remark) {
        settle(afterSaleId, remark, null);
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
        settle(afterSale.getId(), null, refundId);
        return true;
    }

    @Override
    @Transactional
    public void failByRefundNo(String refundNo, String reason) {
        AfterSale afterSale = afterSaleMapper.selectOne(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getRefundNo, refundNo).last("limit 1"));
        if (afterSale == null) {
            return;
        }
        // 原路退回失败：回到可再次操作的状态，由运营决定重试还是线下退
        String backTo = "refund_only".equals(afterSale.getType())
                ? AfterSaleStatus.APPROVED.getCode() : AfterSaleStatus.RETURNED.getCode();
        if (afterSaleMapper.revertRefunding(afterSale.getId(), backTo, reason) == 0) {
            log.info("退款失败回退跳过：售后单已不在退款中 refundNo={}", refundNo);
            return;
        }
        log.warn("微信退款失败，售后单回退 refundNo={} status={} reason={}", refundNo, backTo, reason);
    }

    /**
     * 结算主体：先用带状态条件的 UPDATE 占住售后单，抢不到说明已被别的请求结算过，直接退出。
     * 这一步是重复回调 / 并发点击的唯一闸门，不能换成"先查状态再整行写回"。
     */
    private void settle(Long afterSaleId, String remark, String refundId) {
        AfterSale afterSale = afterSaleMapper.selectById(afterSaleId);
        if (afterSale == null) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        if (AfterSaleStatus.REFUNDED.getCode().equals(afterSale.getStatus())) {
            return;
        }
        if (!SETTLEABLE.contains(afterSale.getStatus())) {
            log.warn("售后单状态不允许退款结算 id={} status={}", afterSaleId, afterSale.getStatus());
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        if (afterSaleMapper.settle(afterSaleId, refundId, remark, now) == 0) {
            log.warn("售后单已被其它请求结算，本次跳过 id={}", afterSaleId);
            return;
        }
        Order order = orderMapper.selectById(afterSale.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        // 应退按当前订单算；实退可能被运营改小（扣磨损/不退运费），差额记成减免
        int payable = refundableAmount(afterSale, order);
        int actual = payable;
        if (afterSale.getActualAmount() != null) {
            actual = Math.min(Math.max(afterSale.getActualAmount(), 0), payable);
        }
        int waived = Math.max(0, payable - actual);

        afterSale.setStatus(AfterSaleStatus.REFUNDED.getCode());
        afterSale.setRefundTime(now);
        afterSale.setActualAmount(actual);
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        if (refundId != null && !refundId.isBlank()) {
            afterSale.setRefundId(refundId);
        }

        boolean fullRefund = settleOrder(order, afterSale, actual, waived);
        restoreBenefits(order, afterSale, actual, fullRefund);
        // 通知用退款后的订单与本次退款金额，发送失败不影响退款结果
        subscribeMessageService.orderRefunded(afterSale, order);
    }

    /**
     * 累计订单与订单行退款；整单结清关单。返回是否已结清（钱退完或减免后视为处理完）。
     * 先记减免再记实退：实退的 SQL 会读 waived_amount 算"应付还差多少"。
     */
    private boolean settleOrder(Order order, AfterSale afterSale, int amount, int waived) {
        if (waived > 0) {
            orderMapper.addWaivedAmount(order.getId(), waived);
        }
        // 只累加金额列：整行 updateById 会把并发期间的发货、支付时间一起写回旧值
        if (amount > 0) {
            orderMapper.addRefundedAmount(order.getId(), amount);
        }
        if (afterSale.getOrderItemId() != null) {
            // 含运费的那一笔金额大于行实付，行上只记到行的剩余可退，别把运费算到商品行上
            orderItemMapper.addRefundedAmount(afterSale.getOrderItemId(), lineRefundAmount(afterSale, amount));
        }
        // 关单条件在 SQL 里判断（已退 + 减免 >= 应付），重复调用无副作用
        orderMapper.closeWhenFullyRefunded(order.getId(), LocalDateTime.now());

        // 回读一次拿库里的累计值：券、积分、成长值都要按"是否真的结清"处理，不能用本次进来时读到的那份
        Order latest = orderMapper.selectById(order.getId());
        if (latest != null) {
            order.setRefundedAmount(latest.getRefundedAmount());
            order.setWaivedAmount(latest.getWaivedAmount());
            order.setStatus(latest.getStatus());
            order.setCloseTime(latest.getCloseTime());
        }
        int payAmount = nz(order.getPayAmount());
        int settled = nz(order.getRefundedAmount()) + nz(order.getWaivedAmount());
        return payAmount > 0 && settled >= payAmount;
    }

    /** 行上累计的退款不超过该行剩余可退，运费只记在订单上 */
    private int lineRefundAmount(AfterSale afterSale, int amount) {
        OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
        if (item == null) {
            return amount;
        }
        int linePay = item.getPayAmount() == null ? 0 : item.getPayAmount();
        int lineRefunded = item.getRefundedAmount() == null ? 0 : item.getRefundedAmount();
        return Math.min(amount, Math.max(0, linePay - lineRefunded));
    }

    /**
     * 退款后归还/扣回权益：券只在整单退完时放回（本身过期则置为已过期）、下单抵扣的积分按退款占比退回、
     * 支付时赠送的积分与成长值按退款占比扣回（等级不即时下调、由每月结算重算），秒杀库存按退货数量回补。
     */
    private void restoreBenefits(Order order, AfterSale afterSale, int amount, boolean fullRefund) {
        int payAmount = nz(order.getPayAmount());
        if (fullRefund) {
            userCouponMapper.releaseByOrderId(order.getId());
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

    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }
}