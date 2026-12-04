package com.mall.service.auth.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.service.auth.SmsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * shortcut: 验证码只存本机内存，单实例可用；多实例部署需换 Redis，且重启会丢未使用的码。
 * shortcut: 真实短信通道未接入，app.sms.enabled=true 时直接报未配置，避免伪造发送成功。
 */
@Service
public class SmsServiceImpl implements SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsServiceImpl.class);
    private static final int EXPIRE_SECONDS = 300;
    private static final int RESEND_SECONDS = 60;
    private static final int DAILY_LIMIT = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Map<String, CodeEntry> codes = new ConcurrentHashMap<>();
    private final Map<String, SendStat> stats = new ConcurrentHashMap<>();

    private final boolean enabled;
    private final String devFixedCode;

    public SmsServiceImpl(@Value("${app.sms.enabled:false}") boolean enabled,
                          @Value("${app.sms.dev-fixed-code:}") String devFixedCode) {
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
        long now = System.currentTimeMillis();
        SendStat stat = stats.computeIfAbsent(phone, k -> new SendStat());
        synchronized (stat) {
            LocalDate today = LocalDate.now();
            if (!today.equals(stat.date)) {
                stat.date = today;
                stat.count = 0;
            }
            if (now - stat.lastSentAt < RESEND_SECONDS * 1000L) {
                throw new BusinessException(ErrorCode.SMS_TOO_FREQUENT);
            }
            if (stat.count >= DAILY_LIMIT) {
                throw new BusinessException(ErrorCode.SMS_TOO_FREQUENT);
            }
            stat.count++;
            stat.lastSentAt = now;
        }
        String code = devFixedCode.matches("\\d{6}") ? devFixedCode : String.format("%06d", RANDOM.nextInt(1_000_000));
        codes.put(phone, new CodeEntry(code, now + EXPIRE_SECONDS * 1000L));
        log.info("本地联调验证码已生成 phone={} code={}", maskPhone(phone), code);
        return new SendResult(EXPIRE_SECONDS, code);
    }

    @Override
    public void verify(String phone, String code) {
        if (code == null || !code.matches("\\d{6}")) {
            throw new BusinessException(ErrorCode.SMS_CODE_INVALID);
        }
        if (!devFixedCode.isBlank() && code.equals(devFixedCode)) {
            return;
        }
        CodeEntry entry = codes.get(phone);
        if (entry == null || entry.expireAt < System.currentTimeMillis() || !entry.code.equals(code)) {
            throw new BusinessException(ErrorCode.SMS_CODE_INVALID);
        }
        codes.remove(phone, entry);
    }

    private String maskPhone(String phone) {
        return phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : "***";
    }

    private record CodeEntry(String code, long expireAt) {
    }

    private static final class SendStat {
        private LocalDate date = LocalDate.now();
        private int count;
        private long lastSentAt;
    }
}
