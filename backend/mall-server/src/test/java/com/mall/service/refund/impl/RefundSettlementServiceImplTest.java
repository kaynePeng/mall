package com.mall.service.refund.impl;

import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 退款结算：重复回调幂等、可退金额封顶。
 */
@ExtendWith(MockitoExtension.class)
class RefundSettlementServiceImplTest {

    @Mock private AfterSaleMapper afterSaleMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private GoodsSkuMapper goodsSkuMapper;
    @Mock private GoodsMapper goodsMapper;
    @Mock private UserCouponMapper userCouponMapper;
    @Mock private OrderPromotionMapper orderPromotionMapper;
    @Mock private SeckillActivityMapper seckillActivityMapper;
    @Mock private PointsService pointsService;
    @Mock private MemberLevelService memberLevelService;
    @Mock private SubscribeMessageService subscribeMessageService;

    private RefundSettlementServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RefundSettlementServiceImpl(afterSaleMapper, orderMapper, orderItemMapper, goodsSkuMapper,
                goodsMapper, userCouponMapper, orderPromotionMapper, seckillActivityMapper, pointsService,
                memberLevelService, subscribeMessageService);
    }

    @Test
    void refundableAmountCapsAtRemaining() {
        Order order = new Order();
        order.setPayAmount(10000);
        order.setRefundedAmount(9000);
        AfterSale afterSale = new AfterSale();
        afterSale.setAmount(5000);

        assertThat(service.refundableAmount(afterSale, order)).isEqualTo(1000);

        order.setRefundedAmount(10000);
        assertThat(service.refundableAmount(afterSale, order)).isZero();
    }

    @Test
    void completeAccumulatesOrderRefundAndKeepsOrderOpen() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(3L);
        afterSale.setOrderId(11L);
        afterSale.setType("refund_only");
        afterSale.setStatus(AfterSaleStatus.APPROVED.getCode());
        afterSale.setAmount(1000);
        Order order = new Order();
        order.setId(11L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setPayAmount(3000);
        order.setFreightAmount(0);
        order.setRefundedAmount(0);
        when(afterSaleMapper.selectById(3L)).thenReturn(afterSale);
        when(orderMapper.selectById(11L)).thenReturn(order);
        when(pointsService.earned(4L, 11L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(3L, "线下已退");

        assertThat(afterSale.getStatus()).isEqualTo(AfterSaleStatus.REFUNDED.getCode());
        assertThat(order.getRefundedAmount()).isEqualTo(1000);
        // 商品实付还没退完，订单不能被关掉
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED.getCode());
        verify(orderMapper).updateById(order);
        verify(subscribeMessageService).orderRefunded(afterSale, order);
    }

    @Test
    void fullRefundReleasesCouponByOrder() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(4L);
        afterSale.setOrderId(11L);
        afterSale.setType("return_refund");
        afterSale.setStatus(AfterSaleStatus.RETURNED.getCode());
        afterSale.setAmount(3000);
        Order order = new Order();
        order.setId(11L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setPayAmount(3000);
        order.setFreightAmount(0);
        order.setRefundedAmount(0);
        when(afterSaleMapper.selectById(4L)).thenReturn(afterSale);
        when(orderMapper.selectById(11L)).thenReturn(order);
        when(pointsService.earned(4L, 11L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(4L, "整单退完");

        // 券的放回交给一条带状态条件的 UPDATE，不再先查再改
        verify(userCouponMapper).releaseByOrderId(11L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CLOSED.getCode());
    }

    @Test
    void partialRefundKeepsCoupon() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(5L);
        afterSale.setOrderId(12L);
        afterSale.setOrderItemId(60L);
        afterSale.setType("refund_only");
        afterSale.setStatus(AfterSaleStatus.APPROVED.getCode());
        afterSale.setAmount(1000);
        Order order = new Order();
        order.setId(12L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setPayAmount(3000);
        order.setFreightAmount(0);
        order.setRefundedAmount(0);
        when(afterSaleMapper.selectById(5L)).thenReturn(afterSale);
        when(orderMapper.selectById(12L)).thenReturn(order);
        when(pointsService.earned(4L, 12L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(5L, "只退一行");

        verify(userCouponMapper, never()).releaseByOrderId(any());
    }

    @Test
    void completeIsIdempotentForRefundedOrder() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(1L);
        afterSale.setStatus(AfterSaleStatus.REFUNDED.getCode());
        when(afterSaleMapper.selectById(1L)).thenReturn(afterSale);

        service.complete(1L, null);

        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
        verifyNoInteractions(orderMapper);
    }
}