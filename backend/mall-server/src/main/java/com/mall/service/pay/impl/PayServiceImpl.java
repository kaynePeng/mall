package com.mall.service.pay.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.OrderStatus;
import com.mall.common.enums.PayChannel;
import com.mall.dto.order.PayReq;
import com.mall.dto.order.PayVO;
import com.mall.entity.order.Order;
import com.mall.entity.user.User;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.notify.SubscribeMessageService;
import com.mall.service.refund.RefundSettlementService;
import com.mall.wechat.WxPayClient;
import com.mall.service.order.OrderService;
import com.mall.service.member.MemberCardOrderService;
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
@RequiredArgsConstructor
public class PayServiceImpl implements PayService {

    private static final Logger log = LoggerFactory.getLogger(PayServiceImpl.class);

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final OrderService orderService;
    private final WxPayClient wxPayClient;
    private final SubscribeMessageService subscribeMessageService;
    private final RefundSettlementService refundSettlementService;
    private final MemberCardOrderService memberCardOrderService;


    public PayVO prepay(Long userId, PayReq req, String clientIp) {
        Order order = orderMapper.selectById(req.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (OrderStatus.PAID.getCode().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.PAY_ALREADY_PAID);
        }
        if (!OrderStatus.UNPAID.getCode().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL);
        }

        String description = "商城订单 " + order.getOrderNo();
        PayChannel channel = PayChannel.ofCode(req.getChannel());
        if (channel == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的支付渠道：" + req.getChannel());
        }
        // 支付方式先落库：回调只带单号，拿不到用户当时选的通道
        orderMapper.update(null, new UpdateWrapper<Order>()
                .eq("id", order.getId())
                .eq("status", OrderStatus.UNPAID.getCode())
                .set("pay_channel", channel.getCode()));

        if (channel == PayChannel.WECHAT_MP) {
            User user = userMapper.selectById(userId);
            if (user == null || user.getOpenidMp() == null) {
                throw new BusinessException(ErrorCode.USER_INVALID_CODE, "缺少小程序 openid，请重新登录");
            }
            return wxPayClient.jsapi(order.getOrderNo(), description, order.getPayAmount(), user.getOpenidMp(), clientIp);
        }
        return wxPayClient.h5(order.getOrderNo(), description, order.getPayAmount(), clientIp);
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
        // 会员卡订单号 VC 开头，商城订单是 M 开头，与商城订单共用同一个回调地址，按前缀分流
        if (outTradeNo.startsWith("VC")) {
            Map<?, ?> cardAmount = (Map<?, ?>) payload.get("amount");
            Integer paid = cardAmount == null || cardAmount.get("total") == null ? null
                    : Integer.valueOf(String.valueOf(cardAmount.get("total")));
            String transactionId = payload.get("transaction_id") == null ? null
                    : String.valueOf(payload.get("transaction_id"));
            if (!memberCardOrderService.settlePaid(outTradeNo, transactionId, paid)) {
                log.warn("会员卡支付通知找不到订单 outTradeNo={}", outTradeNo);
            }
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
        if (OrderStatus.PAID.getCode().equals(order.getStatus())) {
            return;
        }
        orderService.markPaid(order.getId(), payload.get("transaction_id") == null
                ? null : String.valueOf(payload.get("transaction_id")));
        // 订阅消息异步发，失败不影响回调返回
        subscribeMessageService.orderPaid(order);
    }

    /**
     * 微信退款回调：验签 → 解密 → 按 out_refund_no 找售后单。
     * 只有 SUCCESS 才落成已退款；ABNORMAL / CLOSED 把售后单退回可重试状态。
     */
    @Transactional
    public void handleRefundNotify(String body, String signature, String timestamp, String nonce, String serial) {
        Map<?, ?> payload = wxPayClient.parseNotify(body, signature, timestamp, nonce, serial);
        String outRefundNo = String.valueOf(payload.get("out_refund_no"));
        String refundStatus = String.valueOf(payload.get("refund_status"));
        String refundId = payload.get("refund_id") == null ? null : String.valueOf(payload.get("refund_id"));
        if ("SUCCESS".equals(refundStatus)) {
            boolean found = refundSettlementService.completeByRefundNo(outRefundNo, refundId);
            if (!found) {
                log.warn("退款通知找不到售后单 refundNo={}", outRefundNo);
            }
            return;
        }
        if ("ABNORMAL".equals(refundStatus) || "CLOSED".equals(refundStatus)) {
            refundSettlementService.failByRefundNo(outRefundNo, "微信退款未成功：" + refundStatus);
            return;
        }
        log.info("退款通知状态暂不处理 refundNo={} status={}", outRefundNo, refundStatus);
    }
}
