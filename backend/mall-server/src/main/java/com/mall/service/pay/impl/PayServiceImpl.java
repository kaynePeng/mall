package com.mall.service.pay.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.PayReq;
import com.mall.dto.PayVO;
import com.mall.entity.Order;
import com.mall.entity.User;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.UserMapper;
import com.mall.wechat.WxPayClient;
import com.mall.service.order.OrderService;
import com.mall.service.pay.PayService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 支付域：下单只生成预支付参数，支付结果一律以微信回调为准。
 */
@Service
public class PayServiceImpl implements PayService {

    private static final Logger log = LoggerFactory.getLogger(PayServiceImpl.class);

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final OrderService orderService;
    private final WxPayClient wxPayClient;

    public PayServiceImpl(OrderMapper orderMapper, UserMapper userMapper, OrderService orderService,
                      WxPayClient wxPayClient) {
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.orderService = orderService;
        this.wxPayClient = wxPayClient;
    }

    public PayVO prepay(Long userId, PayReq req, String clientIp) {
        Order order = orderMapper.selectById(req.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if ("paid".equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.PAY_ALREADY_PAID);
        }
        if (!"unpaid".equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL);
        }

        String description = "商城订单 " + order.getOrderNo();
        if ("mp-weixin".equals(req.getChannel())) {
            User user = userMapper.selectById(userId);
            if (user == null || user.getOpenidMp() == null) {
                throw new BusinessException(ErrorCode.USER_INVALID_CODE, "缺少小程序 openid，请重新登录");
            }
            return wxPayClient.jsapi(order.getOrderNo(), description, order.getPayAmount(), user.getOpenidMp(), clientIp);
        }
        if ("h5".equals(req.getChannel())) {
            return wxPayClient.h5(order.getOrderNo(), description, order.getPayAmount(), clientIp);
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的支付渠道：" + req.getChannel());
    }

    /**
     * 微信支付回调：验签 → 解密 → 校验金额 → 按 out_trade_no 幂等置为已支付。
     * 重复通知按成功返回，避免微信持续重推。
     */
    @Transactional
    public void handleNotify(String body, String signature, String timestamp, String nonce, String serial) {
        Map<?, ?> payload = wxPayClient.parseNotify(body, signature, timestamp, nonce, serial);
        String tradeState = String.valueOf(payload.get("trade_state"));
        String outTradeNo = String.valueOf(payload.get("out_trade_no"));
        if (!"SUCCESS".equals(tradeState)) {
            log.info("支付通知非成功态 outTradeNo={} state={}", outTradeNo, tradeState);
            return;
        }
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, outTradeNo).last("limit 1"));
        if (order == null) {
            log.warn("支付通知找不到订单 outTradeNo={}", outTradeNo);
            return;
        }
        Map<?, ?> amount = (Map<?, ?>) payload.get("amount");
        if (amount != null && amount.get("total") != null
                && !order.getPayAmount().equals(Integer.valueOf(String.valueOf(amount.get("total"))))) {
            log.error("支付金额不一致 outTradeNo={} order={} notify={}", outTradeNo,
                    order.getPayAmount(), amount.get("total"));
            throw new BusinessException(ErrorCode.ORDER_AMOUNT_ILLEGAL);
        }
        if ("paid".equals(order.getStatus())) {
            return;
        }
        orderService.markPaid(order.getId(), payload.get("transaction_id") == null
                ? null : String.valueOf(payload.get("transaction_id")));
    }
}
