package com.mall.service.auth;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 验证码与限频计数：Redis 为主（多实例共享、重启不丢），Redis 不可用时退回本机内存，
 * 单机联调仍能跑，只是退化成原来的行为。
 */
@Component
public class SmsCodeStore {

    private static final Logger log = LoggerFactory.getLogger(SmsCodeStore.class);

    private static final int EXPIRE_SECONDS = 300;
    private static final int RESEND_SECONDS = 60;
    private static final int DAILY_LIMIT = 10;

    private static final String CODE_KEY = "mall:sms:code:";
    private static final String LAST_KEY = "mall:sms:last:";
    private static final String DAILY_KEY = "mall:sms:daily:";

    private final StringRedisTemplate redis;
    /** 仅 Redis 不可用时使用 */
    private final Map<String, CodeEntry> codes = new ConcurrentHashMap<>();
    private final Map<String, SendStat> stats = new ConcurrentHashMap<>();

    public SmsCodeStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public int expireSeconds() {
        return EXPIRE_SECONDS;
    }

    /** 限频：60 秒重发窗口 + 当日上限，超了直接抛 SMS_TOO_FREQUENT */
    public void checkRateLimit(String phone) {
        if (!rateLimitInRedis(phone)) {
            rateLimitInMemory(phone);
        }
    }

    public void put(String phone, String code) {
        try {
            redis.opsForValue().set(CODE_KEY + phone, code, Duration.ofSeconds(EXPIRE_SECONDS));
            codes.remove(phone);
        } catch (RuntimeException e) {
            log.warn("验证码写 Redis 失败，存在本机内存：{}", e.getMessage());
            codes.put(phone, new CodeEntry(code, System.currentTimeMillis() + EXPIRE_SECONDS * 1000L));
        }
    }

    /** 取码即删，保证一次有效；Redis 读失败才看内存 */
    public String take(String phone) {
        try {
            String saved = redis.opsForValue().getAndDelete(CODE_KEY + phone);
            if (saved != null) {
                return saved;
            }
        } catch (RuntimeException e) {
            log.warn("验证码读 Redis 失败，改用本机内存：{}", e.getMessage());
        }
        CodeEntry entry = codes.remove(phone);
        if (entry == null || entry.expireAt < System.currentTimeMillis()) {
            return null;
        }
        return entry.code;
    }

    /**
     * 发送失败时归还刚占用的额度：清掉 60 秒窗口并把当日计数减 1，
     * 避免服务商抖动把用户锁在重发冷却里。Redis 与内存两边都试。
     */
    public void release(String phone) {
        try {
            redis.delete(LAST_KEY + phone);
            String dailyKey = DAILY_KEY + phone + ":" + LocalDate.now();
            Long count = redis.opsForValue().decrement(dailyKey);
            if (count != null && count <= 0) {
                redis.delete(dailyKey);
            }
        } catch (RuntimeException e) {
            log.warn("归还短信额度写 Redis 失败：{}", e.getMessage());
        }
        SendStat stat = stats.get(phone);
        if (stat != null) {
            synchronized (stat) {
                stat.count = Math.max(0, stat.count - 1);
                stat.lastSentAt = 0;
            }
        }
    }

    /** 返回 false 表示 Redis 不可用，由调用方走内存兜底 */
    private boolean rateLimitInRedis(String phone) {
        try {
            Boolean first = redis.opsForValue()
                    .setIfAbsent(LAST_KEY + phone, "1", Duration.ofSeconds(RESEND_SECONDS));
            if (!Boolean.TRUE.equals(first)) {
                throw new BusinessException(ErrorCode.SMS_TOO_FREQUENT);
            }
            String dailyKey = DAILY_KEY + phone + ":" + LocalDate.now();
            Long count = redis.opsForValue().increment(dailyKey);
            if (count != null && count == 1L) {
                redis.expire(dailyKey, Duration.ofDays(1));
            }
            if (count != null && count > DAILY_LIMIT) {
                throw new BusinessException(ErrorCode.SMS_TOO_FREQUENT);
            }
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("验证码限频走 Redis 失败，退回本机内存：{}", e.getMessage());
            return false;
        }
    }

    private void rateLimitInMemory(String phone) {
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
    }

    private record CodeEntry(String code, long expireAt) {
    }

    private static final class SendStat {
        private LocalDate date = LocalDate.now();
        private int count;
        private long lastSentAt;
    }
}