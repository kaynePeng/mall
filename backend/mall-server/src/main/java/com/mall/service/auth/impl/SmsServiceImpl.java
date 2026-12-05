package com.mall.service.auth.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.service.auth.SmsCodeStore;
import com.mall.service.auth.SmsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * 短信验证码：未配置短信通道时明确报错，不伪造发送成功。
 * 本地联调可用 app.sms.dev-fixed-code 指定固定验证码，生产必须留空。
 * 验证码存取与限频见 {@link SmsCodeStore}（Redis 为主，内存兜底）。
 */
@Service
public class SmsServiceImpl implements SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SmsCodeStore codeStore;
    private final boolean enabled;
    private final String devFixedCode;

    public SmsServiceImpl(SmsCodeStore codeStore,
                          @Value("${app.sms.enabled:false}") boolean enabled,
                          @Value("${app.sms.dev-fixed-code:}") String devFixedCode) {
        this.codeStore = codeStore;
        this.enabled = enabled;
        this.devFixedCode = devFixedCode == null ? "" : devFixedCode.trim();
    }

    @Override
    public SendResult send(String phone) {
        if (devFixedCode.isBlank()) {
            if (!enabled) {
                throw new BusinessException(ErrorCode.SMS_NOT_CONFIGURED);
            }
            throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "短信通道尚未接入");
        }
        codeStore.checkRateLimit(phone);
        String code = devFixedCode.matches("\\d{6}")
                ? devFixedCode
                : String.format("%06d", RANDOM.nextInt(1_000_000));
        codeStore.put(phone, code);
        // dev 固定码可读，方便本地联调直接看日志
        log.info("验证码已生成 phone={} code={}", maskPhone(phone), code);
        return new SendResult(codeStore.expireSeconds(), code);
    }

    @Override
    public void verify(String phone, String code) {
        if (code == null || !code.matches("\\d{6}")) {
            throw new BusinessException(ErrorCode.SMS_CODE_INVALID);
        }
        if (!devFixedCode.isBlank() && code.equals(devFixedCode)) {
            return;
        }
        String saved = codeStore.take(phone);
        if (saved == null || !saved.equals(code)) {
            throw new BusinessException(ErrorCode.SMS_CODE_INVALID);
        }
    }

    private String maskPhone(String phone) {
        return phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : "***";
    }
}