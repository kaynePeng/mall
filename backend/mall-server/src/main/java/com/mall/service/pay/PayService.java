package com.mall.service.pay;

import com.mall.dto.order.PayReq;
import com.mall.dto.order.PayVO;

/**
 * 支付：下单预支付与微信回调处理。回调必须验签解密后按 out_trade_no 幂等。
 */
public interface PayService {

    PayVO prepay(Long userId, PayReq req, String clientIp);

    void handleNotify(String body, String signature, String timestamp, String nonce, String serial);

    /** 微信退款结果回调：验签解密后按 out_refund_no 结算，SUCCESS 才置已退款 */
    void handleRefundNotify(String body, String signature, String timestamp, String nonce, String serial);
}
