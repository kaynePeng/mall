package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.BusinessException;
import com.mall.common.Result;
import com.mall.dto.order.PayReq;
import com.mall.dto.order.PayVO;
import com.mall.security.UserContext;
import com.mall.service.pay.PayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "支付")
@RestController
@RequestMapping("/api/pay")
@RequiredArgsConstructor
public class PayController {

    private static final Logger log = LoggerFactory.getLogger(PayController.class);

    private final PayService payService;


    @Operation(summary = "预支付下单")
    @PostMapping("/prepay")
    public Result<PayVO> prepay(@RequestBody @Valid PayReq req, HttpServletRequest request) {
        return Result.ok(payService.prepay(UserContext.requireUserId(), req, clientIp(request)));
    }

    /**
     * 微信支付回调：必须返回微信约定的报文，不能包 Result，否则微信会一直重推。
     * /api/pay/notify 在 AuthInterceptor 白名单内，靠验签保证真实性。
     */
    @PostMapping("/notify")
    public Map<String, String> notify(@RequestBody String body,
                                      @RequestHeader(value = "Wechatpay-Signature", required = false) String signature,
                                      @RequestHeader(value = "Wechatpay-Timestamp", required = false) String timestamp,
                                      @RequestHeader(value = "Wechatpay-Nonce", required = false) String nonce,
                                      @RequestHeader(value = "Wechatpay-Serial", required = false) String serial) {
        try {
            payService.handleNotify(body, signature, timestamp, nonce, serial);
            return Map.of("code", "SUCCESS", "message", "成功");
        } catch (BusinessException e) {
            log.error("支付回调处理失败：{}", e.getMessage());
            return Map.of("code", "FAIL", "message", e.getMessage());
        }
    }

    /**
     * 微信退款结果回调：同样返回微信约定报文，且必须验签；/api/pay/refund-notify 在白名单内。
     */
    @PostMapping("/refund-notify")
    public Map<String, String> refundNotify(@RequestBody String body,
                                            @RequestHeader(value = "Wechatpay-Signature", required = false) String signature,
                                            @RequestHeader(value = "Wechatpay-Timestamp", required = false) String timestamp,
                                            @RequestHeader(value = "Wechatpay-Nonce", required = false) String nonce,
                                            @RequestHeader(value = "Wechatpay-Serial", required = false) String serial) {
        try {
            payService.handleRefundNotify(body, signature, timestamp, nonce, serial);
            return Map.of("code", "SUCCESS", "message", "成功");
        } catch (BusinessException e) {
            log.error("退款回调处理失败：{}", e.getMessage());
            return Map.of("code", "FAIL", "message", e.getMessage());
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
