package com.mall.service.auth.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.SmsProperties;
import com.mall.service.auth.SmsCodeStore;
import com.mall.service.auth.SmsService;
import com.mall.sms.AliyunSmsClient;
import com.mall.sms.SmsSender;
import com.mall.sms.TencentSmsClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * 短信验证码：按 app.sms.provider 走阿里云或腾讯云，未配置时明确报错，不伪造发送成功。
 * 本地联调可用 app.sms.dev-fixed-code 指定固定验证码，生产必须留空（此时不调用服务商）。
 * 验证码存取与限频见 {@link SmsCodeStore}（Redis 为主，内存兜底）。
 */
@Service
public class SmsServiceImpl implements SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SmsCodeStore codeStore;
    private final SmsProperties props;
    private final AliyunSmsClient aliyunSmsClient;
    private final TencentSmsClient tencentSmsClient;

    public SmsServiceImpl(SmsCodeStore codeStore, SmsProperties props,
                          AliyunSmsClient aliyunSmsClient, TencentSmsClient tencentSmsClient) {
        this.codeStore = codeStore;
        this.props = props;
        this.aliyunSmsClient = aliyunSmsClient;
        this.tencentSmsClient = tencentSmsClient;
    }

    @Override
    public SendResult send(String phone) {
        // dev 固定码：不调用服务商，把码写进存储，接口回给前端方便联调
        if (props.devMode()) {
            codeStore.checkRateLimit(phone);
            String code = props.getDevFixedCode().matches("\\d{6}")
                    ? props.getDevFixedCode() : randomCode();
            codeStore.put(phone, code);
            log.info("验证码已生成（dev 固定码） phone={} code={}", maskPhone(phone), code);
            return new SendResult(codeStore.expireSeconds(), code);
        }
        if (!props.channelConfigured()) {
            throw new BusinessException(ErrorCode.SMS_NOT_CONFIGURED);
        }
        codeStore.checkRateLimit(phone);
        String code = randomCode();
        SmsSender sender = props.tencent() ? tencentSmsClient : aliyunSmsClient;
        try {
            sender.sendCode(phone, code);
        } catch (RuntimeException e) {
            // 发不出去就把刚占用的重发窗口与当日额度还回去，用户可立即重试
            codeStore.release(phone);
            throw e;
        }
        codeStore.put(phone, code);
        log.info("验证码短信已发送 phone={} provider={}", maskPhone(phone), props.getProvider());
        return new SendResult(codeStore.expireSeconds(), null);
    }

    @Override
    public void verify(String phone, String code) {
        if (code == null || !code.matches("\\d{6}")) {
            throw new BusinessException(ErrorCode.SMS_CODE_INVALID);
        }
        if (props.devMode() && code.equals(props.getDevFixedCode())) {
            return;
        }
        String saved = codeStore.take(phone);
        if (saved == null || !saved.equals(code)) {
            throw new BusinessException(ErrorCode.SMS_CODE_INVALID);
        }
    }

    private static String randomCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private String maskPhone(String phone) {
        return phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : "***";
    }
}