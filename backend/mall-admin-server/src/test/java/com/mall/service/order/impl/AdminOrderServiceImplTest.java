package com.mall.service.order.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.CouponStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.dto.order.AdminShipReq;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.order.OrderPromotion;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.marketing.SeckillActivityMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.order.OrderPromotionMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.notify.SubscribeMessageService;
import com.mall.service.points.PointsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminOrderServiceImplTest {

    @Mock private OrderMapper orderMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private GoodsSkuMapper goodsSkuMapper;
    @Mock private UserCouponMapper couponMapper;
    @Mock private SeckillActivityMapper seckillMapper;
    @Mock private OrderPromotionMapper promotionMapper;
    @Mock private PointsService pointsService;
    @Mock private SubscribeMessageService subscribeMessageService;

    private AdminOrderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminOrderServiceImpl(orderMapper, orderItemMapper, goodsSkuMapper, couponMapper,
                seckillMapper, promotionMapper, pointsService, subscribeMessageService);
    }

    private Order order(long id, String status, int payAmount) {
        Order order = new Order();
        order.setId(id);
        order.setOrderNo("M2026010100" + id);
        order.setUserId(4L);
        order.setStatus(status);
        order.setPayAmount(payAmount);
        return order;
    }

    private AdminShipReq shipReq(String company, String trackingNo) {
        AdminShipReq req = new AdminShipReq();
        req.setCompany(company);
        req.setTrackingNo(trackingNo);
        return req;
    }

    /** 只有已付款的订单能发货，其它状态直接拒绝 */
    @Test
    void shipOnlyWorksOnPaidOrder() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.UNPAID.getCode(), 10000));
        when(orderMapper.update(isNull(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.ship(40L, shipReq("顺丰", "SF123456")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.ORDER_STATUS_ILLEGAL.getCode()));
        verifyNoInteractions(subscribeMessageService);
    }

    /** 发货把物流公司与单号去空格后落库，并推送订阅消息 */
    @Test
    void shipNotifiesWithTrimmedTrackingInfo() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.PAID.getCode(), 10000));
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        service.ship(40L, shipReq(" 顺丰 ", " SF123456 "));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(subscribeMessageService).orderShipped(captor.capture());
        Order notified = captor.getValue();
        assertThat(notified.getStatus()).isEqualTo(OrderStatus.SHIPPED.getCode());
        assertThat(notified.getCompany()).isEqualTo("顺丰");
        assertThat(notified.getTrackingNo()).isEqualTo("SF123456");
    }

    /** 订单不存在时发货报 ORDER_NOT_FOUND */
    @Test
    void shipRefusesMissingOrder() {
        when(orderMapper.selectById(40L)).thenReturn(null);

        assertThatThrownBy(() -> service.ship(40L, shipReq("顺丰", "SF123456")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.ORDER_NOT_FOUND.getCode()));
        verifyNoInteractions(subscribeMessageService);
    }

    /** 已付款订单不能后台关单，必须走退款 */
    @Test
    void closeRefusesPaidOrder() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.PAID.getCode(), 10000));

        assertThatThrownBy(() -> service.close(40L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仅待付款订单可关闭");
        verify(orderMapper, never()).update(any(), any());
    }

    /** 关单回补库存、放回优惠券、退回抵扣的积分 */
    @Test
    void closeRestoresStockCouponAndPoints() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.UNPAID.getCode(), 10000));
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        OrderItem item = new OrderItem();
        item.setSkuId(9L);
        item.setQuantity(2);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item));

        OrderPromotion promotion = new OrderPromotion();
        promotion.setPointsUsed(500);
        when(promotionMapper.selectOne(any())).thenReturn(promotion);

        service.close(40L);

        verify(goodsSkuMapper).restoreStock(9L, 2);
        // 券放回同样走一条带状态的 UPDATE，不再查出来改状态再写回
        verify(couponMapper).releaseByOrderId(40L);
        verify(couponMapper, never()).updateById(any(UserCoupon.class));
        verify(pointsService).refund(4L, 500, 40L, "后台关单退回积分");
    }

    /** 并发下状态已被改，条件更新没命中就直接报错，不再回补 */
    @Test
    void closeRefusesWhenStatusChangedConcurrently() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.UNPAID.getCode(), 10000));
        when(orderMapper.update(isNull(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.close(40L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("订单状态已变化");
        verify(goodsSkuMapper, never()).restoreStock(anyLong(), anyInt());
        verify(pointsService, never()).refund(anyLong(), anyInt(), anyLong(), anyString());
    }

    /** 秒杀单关单时同步回补活动库存 */
    @Test
    void closeRestoresSeckillStock() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.UNPAID.getCode(), 2000));
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        OrderItem item = new OrderItem();
        item.setSkuId(null);
        item.setQuantity(3);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item));

        OrderPromotion promotion = new OrderPromotion();
        promotion.setSeckillId(11L);
        when(promotionMapper.selectOne(any())).thenReturn(promotion);

        service.close(40L);

        verify(seckillMapper).restoreStock(11L, 3);
        verify(pointsService, never()).refund(anyLong(), anyInt(), anyLong(), anyString());
    }
}