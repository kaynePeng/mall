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

    @Test
    void shipRefusesMissingOrder() {
        when(orderMapper.selectById(40L)).thenReturn(null);

        assertThatThrownBy(() -> service.ship(40L, shipReq("顺丰", "SF123456")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.ORDER_NOT_FOUND.getCode()));
        verifyNoInteractions(subscribeMessageService);
    }

    @Test
    void closeRefusesPaidOrder() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.PAID.getCode(), 10000));

        assertThatThrownBy(() -> service.close(40L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仅待付款订单可关闭");
        verify(orderMapper, never()).update(any(), any());
    }

    @Test
    void closeRestoresStockCouponAndPoints() {
        when(orderMapper.selectById(40L)).thenReturn(order(40L, OrderStatus.UNPAID.getCode(), 10000));
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        OrderItem item = new OrderItem();
        item.setSkuId(9L);
        item.setQuantity(2);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item));

        UserCoupon coupon = new UserCoupon();
        coupon.setId(70L);
        coupon.setStatus(CouponStatus.USED.getCode());
        coupon.setOrderId(40L);
        when(couponMapper.selectOne(any())).thenReturn(coupon);

        OrderPromotion promotion = new OrderPromotion();
        promotion.setPointsUsed(500);
        when(promotionMapper.selectOne(any())).thenReturn(promotion);

        service.close(40L);

        verify(goodsSkuMapper).restoreStock(9L, 2);
        assertThat(coupon.getStatus()).isEqualTo(CouponStatus.VALID.getCode());
        assertThat(coupon.getOrderId()).isNull();
        verify(couponMapper).updateById(coupon);
        verify(pointsService).refund(4L, 500, 40L, "后台关单退回积分");
    }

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