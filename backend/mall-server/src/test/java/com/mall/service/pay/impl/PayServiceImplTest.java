package com.mall.service.pay.impl;

import com.mall.common.BusinessException;
import com.mall.common.enums.OrderStatus;
import com.mall.dto.order.PayReq;
import com.mall.entity.order.Order;
import com.mall.entity.user.User;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.notify.SubscribeMessageService;
import com.mall.service.refund.RefundSettlementService;
import com.mall.service.order.OrderService;
import com.mall.service.member.MemberCardOrderService;
import com.mall.wechat.WxPayClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 预支付：支付方式要落库（回调只带单号），未知渠道直接拒绝。
 */
@ExtendWith(MockitoExtension.class)
class PayServiceImplTest {

    @Mock private OrderMapper orderMapper;
    @Mock private UserMapper userMapper;
    @Mock private OrderService orderService;
    @Mock private WxPayClient wxPayClient;
    @Mock private SubscribeMessageService subscribeMessageService;
    @Mock private RefundSettlementService refundSettlementService;
    @Mock private MemberCardOrderService memberCardOrderService;

    private PayServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PayServiceImpl(orderMapper, userMapper, orderService, wxPayClient, subscribeMessageService, refundSettlementService, memberCardOrderService);
    }

    /** 支付渠道先落库再发起预付，避免回调时找不到渠道 */
    @Test
    void prepayPersistsChannelBeforeCreatingPayment() {
        when(orderMapper.selectById(1L)).thenReturn(unpaid());
        User user = new User();
        user.setOpenidMp("openid-mp");
        when(userMapper.selectById(4L)).thenReturn(user);

        service.prepay(4L, req("mp-weixin"), "127.0.0.1");

        ArgumentCaptor<UpdateWrapper<Order>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(orderMapper).update(any(), captor.capture());
        assertThat(captor.getValue().getSqlSet()).contains("pay_channel");
        verify(wxPayClient).jsapi(anyString(), anyString(), anyInt(), anyString(), anyString());
    }

    /** 未知支付渠道直接拒绝，不动订单 */
    @Test
    void unknownChannelIsRejectedWithoutTouchingOrder() {
        when(orderMapper.selectById(1L)).thenReturn(unpaid());

        assertThatThrownBy(() -> service.prepay(4L, req("alipay"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不支持的支付渠道");
        verify(orderMapper, never()).update(any(), any());
        verify(wxPayClient, never()).h5(anyString(), anyString(), anyInt(), anyString());
    }

    private PayReq req(String channel) {
        PayReq req = new PayReq();
        req.setOrderId(1L);
        req.setChannel(channel);
        return req;
    }

    private Order unpaid() {
        Order order = new Order();
        order.setId(1L);
        order.setOrderNo("M202612060000001");
        order.setUserId(4L);
        order.setStatus(OrderStatus.UNPAID.getCode());
        order.setPayAmount(32900);
        return order;
    }
}