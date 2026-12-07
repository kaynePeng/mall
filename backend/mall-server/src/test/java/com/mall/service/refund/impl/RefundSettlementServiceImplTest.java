package com.mall.service.refund.impl;

import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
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
import static org.mockito.ArgumentMatchers.eq;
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

    /** 可退金额不超过订单剩余可退；商品实付退完的那一笔把运费一起退 */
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

    /** 最后一笔商品退款带上运费：账面记全额，钱也得全额到买家 */
    @Test
    void lastLineRefundCarriesFreight() {
        Order order = new Order();
        order.setPayAmount(9700);
        order.setFreightAmount(800);
        order.setRefundedAmount(8100);
        AfterSale afterSale = new AfterSale();
        afterSale.setAmount(800);

        // 商品还剩 800，退完这一笔把 800 运费一起退，合计 1600
        assertThat(service.refundableAmount(afterSale, order)).isEqualTo(1600);
    }

    /** 商品没退完时不退运费 */
    @Test
    void partialRefundDoesNotCarryFreight() {
        Order order = new Order();
        order.setPayAmount(9700);
        order.setFreightAmount(800);
        order.setRefundedAmount(0);
        AfterSale afterSale = new AfterSale();
        afterSale.setAmount(4000);

        assertThat(service.refundableAmount(afterSale, order)).isEqualTo(4000);
    }

    /** 部分退款只累加已退金额，订单不关 */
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
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(1);
        // 第一次进方法读订单，第二次是累加后回读最新累计值
        when(orderMapper.selectById(11L)).thenReturn(order, orderWith(order, 1000, OrderStatus.COMPLETED.getCode()));
        when(pointsService.earned(4L, 11L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(3L, "线下已退");

        assertThat(afterSale.getStatus()).isEqualTo(AfterSaleStatus.REFUNDED.getCode());
        assertThat(order.getRefundedAmount()).isEqualTo(1000);
        // 商品实付还没退完，订单不能被关掉
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED.getCode());
        verify(orderMapper).addRefundedAmount(11L, 1000);
        verify(orderMapper).closeWhenFullyRefunded(eq(11L), any());
        // 整行写回会把并发期间的其它字段覆盖掉，这里必须没有
        verify(orderMapper, never()).updateById(any(Order.class));
        verify(subscribeMessageService).orderRefunded(afterSale, order);
    }

    /** 整单退完放回优惠券并关单 */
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
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(1);
        when(orderMapper.selectById(11L)).thenReturn(order, orderWith(order, 3000, OrderStatus.CLOSED.getCode()));
        when(pointsService.earned(4L, 11L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(4L, "整单退完");

        // 券的放回交给一条带状态条件的 UPDATE，不再先查再改
        verify(userCouponMapper).releaseByOrderId(11L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CLOSED.getCode());
    }

    /** 部分退款不动优惠券 */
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
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(1);
        when(orderMapper.selectById(12L)).thenReturn(order, orderWith(order, 1000, OrderStatus.COMPLETED.getCode()));
        when(pointsService.earned(4L, 12L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(5L, "只退一行");

        verify(userCouponMapper, never()).releaseByOrderId(any());
    }

    /** 按行退款对订单与订单行各发一条累加 UPDATE，不走整行写回 */
    @Test
    void lineRefundAddsToItemAndOrderByAtomicUpdate() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(6L);
        afterSale.setOrderId(13L);
        afterSale.setOrderItemId(60L);
        afterSale.setType("refund_only");
        afterSale.setStatus(AfterSaleStatus.APPROVED.getCode());
        afterSale.setAmount(800);
        Order order = new Order();
        order.setId(13L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setPayAmount(3000);
        order.setFreightAmount(800);
        order.setRefundedAmount(0);
        when(afterSaleMapper.selectById(6L)).thenReturn(afterSale);
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(1);
        when(orderMapper.selectById(13L)).thenReturn(order, orderWith(order, 800, OrderStatus.COMPLETED.getCode()));
        when(pointsService.earned(4L, 13L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(6L, "退一行");

        // 订单与订单行的已退金额各一条 UPDATE，且都不走整行写回
        verify(orderMapper).addRefundedAmount(13L, 800);
        verify(orderItemMapper).addRefundedAmount(60L, 800);
        verify(orderItemMapper, never()).updateById(any(com.mall.entity.order.OrderItem.class));
    }

    /** 已减免的钱不会再退，剩余可退额度要把它扣掉 */
    @Test
    void refundableAmountExcludesWaivedPart() {
        Order order = new Order();
        order.setPayAmount(10000);
        order.setRefundedAmount(3000);
        order.setWaivedAmount(2000);
        AfterSale afterSale = new AfterSale();
        afterSale.setAmount(8000);

        // 应付 10000，已退 3000 + 已减免 2000，只剩 5000
        assertThat(service.refundableAmount(afterSale, order)).isEqualTo(5000);
    }

    /** 改小退款金额：少退的差额记成订单减免，实退按库里的值入账 */
    @Test
    void reducedRefundRecordsWaivedAmount() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(9L);
        afterSale.setOrderId(11L);
        afterSale.setType("return_refund");
        afterSale.setStatus(AfterSaleStatus.RETURNED.getCode());
        afterSale.setAmount(3000);
        afterSale.setActualAmount(2000);
        Order order = new Order();
        order.setId(11L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setPayAmount(3000);
        order.setFreightAmount(0);
        order.setRefundedAmount(0);
        when(afterSaleMapper.selectById(9L)).thenReturn(afterSale);
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(1);
        when(orderMapper.selectById(11L)).thenReturn(order, orderWith(order, 2000, 1000, OrderStatus.CLOSED.getCode()));
        when(pointsService.earned(4L, 11L)).thenReturn(30);
        when(memberLevelService.growthForPayment(3000)).thenReturn(300);

        service.complete(9L, "扣磨损 10 元");

        // 先记减免再记实退，实退的 SQL 会读 waived_amount 算差额
        var inOrder = org.mockito.Mockito.inOrder(orderMapper);
        inOrder.verify(orderMapper).addWaivedAmount(11L, 1000);
        inOrder.verify(orderMapper).addRefundedAmount(11L, 2000);
        assertThat(afterSale.getActualAmount()).isEqualTo(2000);
        // 实退 + 减免已经等于应付，货全退完了：券照样放回、订单关掉
        verify(userCouponMapper).releaseByOrderId(11L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CLOSED.getCode());
    }

    /** 少退的部分按实退折算权益，不能按应退全额扣回积分 */
    @Test
    void benefitsProrateByActualAmount() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(10L);
        afterSale.setOrderId(16L);
        afterSale.setType("refund_only");
        afterSale.setStatus(AfterSaleStatus.APPROVED.getCode());
        afterSale.setAmount(5000);
        afterSale.setActualAmount(4000);
        Order order = new Order();
        order.setId(16L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setPayAmount(10000);
        order.setFreightAmount(0);
        order.setRefundedAmount(0);
        when(afterSaleMapper.selectById(10L)).thenReturn(afterSale);
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(1);
        when(orderMapper.selectById(16L)).thenReturn(order, orderWith(order, 4000, 1000, OrderStatus.COMPLETED.getCode()));
        when(pointsService.earned(4L, 16L)).thenReturn(100);
        when(memberLevelService.growthForPayment(10000)).thenReturn(1000);

        service.complete(10L, "扣磨损");

        verify(pointsService).revoke(4L, 40, 16L, "订单退款扣回赠送积分");
        verify(memberLevelService).revokeGrowth(4L, 400);
        verify(userCouponMapper, never()).releaseByOrderId(any());
    }

    /** 库里的最新一行：累加后的已退金额与新状态 */
    private static Order orderWith(Order source, int refunded, String status) {
        return orderWith(source, refunded, 0, status);
    }

    private static Order orderWith(Order source, int refunded, int waived, String status) {
        Order copy = new Order();
        copy.setId(source.getId());
        copy.setUserId(source.getUserId());
        copy.setPayAmount(source.getPayAmount());
        copy.setFreightAmount(source.getFreightAmount());
        copy.setRefundedAmount(refunded);
        copy.setWaivedAmount(waived);
        copy.setStatus(status);
        return copy;
    }

    /** 已退款的售后单再结算直接返回，保证幂等 */
    @Test
    void completeIsIdempotentForRefundedOrder() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(1L);
        afterSale.setStatus(AfterSaleStatus.REFUNDED.getCode());
        when(afterSaleMapper.selectById(1L)).thenReturn(afterSale);

        service.complete(1L, null);

        verify(afterSaleMapper, never()).settle(any(), any(), any(), any());
        verifyNoInteractions(orderMapper);
    }

    /** 并发下条件更新没抢到售后单，就不许再累加金额、关单和发通知 */
    @Test
    void completeStopsWhenAnotherRequestAlreadySettled() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(7L);
        afterSale.setOrderId(14L);
        afterSale.setType("refund_only");
        afterSale.setStatus(AfterSaleStatus.APPROVED.getCode());
        afterSale.setAmount(1000);
        when(afterSaleMapper.selectById(7L)).thenReturn(afterSale);
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(0);

        service.complete(7L, null);

        verifyNoInteractions(orderMapper, userCouponMapper, pointsService, subscribeMessageService);
    }

    /** 含运费的那一笔：订单记全额，商品行只记到该行剩余可退 */
    @Test
    void lineRefundNeverExceedsLineRemaining() {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(8L);
        afterSale.setOrderId(15L);
        afterSale.setOrderItemId(61L);
        afterSale.setType("return_refund");
        afterSale.setStatus(AfterSaleStatus.RETURNED.getCode());
        afterSale.setAmount(800);
        Order order = new Order();
        order.setId(15L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setPayAmount(9700);
        order.setFreightAmount(800);
        order.setRefundedAmount(8100);
        OrderItem item = new OrderItem();
        item.setId(61L);
        item.setPayAmount(8900);
        item.setRefundedAmount(8100);
        when(afterSaleMapper.selectById(8L)).thenReturn(afterSale);
        when(afterSaleMapper.settle(any(), any(), any(), any())).thenReturn(1);
        when(orderMapper.selectById(15L)).thenReturn(order, orderWith(order, 9700, OrderStatus.CLOSED.getCode()));
        when(orderItemMapper.selectById(61L)).thenReturn(item);
        when(pointsService.earned(4L, 15L)).thenReturn(30);
        when(memberLevelService.growthForPayment(9700)).thenReturn(970);

        service.complete(8L, "退完最后一行");

        // 订单拿到 800 + 800 运费；商品行只剩 800，不能被运费撑爆
        verify(orderMapper).addRefundedAmount(15L, 1600);
        verify(orderItemMapper).addRefundedAmount(61L, 800);
    }
}