package com.mall.service.auth;

import com.mall.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SmsCodeStoreTest {

    private static final String PHONE = "13800000000";
    private static final String CODE_KEY = "mall:sms:code:" + PHONE;
    private static final String LAST_KEY = "mall:sms:last:" + PHONE;

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ValueOperations<String, String> valueOps;

    private SmsCodeStore store;

    @BeforeEach
    void setUp() {
        store = new SmsCodeStore(redis);
    }

    /** 发送频率限制走 Redis 窗口，并按天累计计数 */
    @Test
    void rateLimitUsesRedisWindowAndDailyCounter() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(eq(LAST_KEY), eq("1"), any(Duration.class))).thenReturn(true);
        when(valueOps.increment(startsWith("mall:sms:daily:" + PHONE + ":"))).thenReturn(1L);

        store.checkRateLimit(PHONE);

        // 当日计数首次创建时补一天过期，否则计数永不过期
        verify(redis).expire(startsWith("mall:sms:daily:" + PHONE + ":"), eq(Duration.ofDays(1)));
    }

    /** 窗口期内重复发送被拒绝 */
    @Test
    void resendInsideWindowIsRejected() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(eq(LAST_KEY), anyString(), any(Duration.class))).thenReturn(false);

        assertThatThrownBy(() -> store.checkRateLimit(PHONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("频繁");
    }

    /** Redis 不可用时限流退回内存，仍能拦住重复发送 */
    @Test
    void redisDownFallsBackToMemoryRateLimit() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(eq(LAST_KEY), anyString(), any(Duration.class)))
                .thenThrow(new RedisConnectionFailureException("down"));

        store.checkRateLimit(PHONE);

        assertThatThrownBy(() -> store.checkRateLimit(PHONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("频繁");
    }

    /** 验证码写入 Redis，且只能取一次 */
    @Test
    void codeIsWrittenToRedisAndTakenOnce() {
        when(redis.opsForValue()).thenReturn(valueOps);

        store.put(PHONE, "123456");
        verify(valueOps).set(eq(CODE_KEY), eq("123456"), any(Duration.class));

        when(valueOps.getAndDelete(CODE_KEY)).thenReturn("123456");
        assertThat(store.take(PHONE)).isEqualTo("123456");
    }

    /** Redis 不可用时验证码存内存，校验照样能过 */
    @Test
    void codeSurvivesInMemoryWhenRedisIsDown() {
        when(redis.opsForValue()).thenReturn(valueOps);
        doThrow(new RedisConnectionFailureException("down"))
                .when(valueOps).set(anyString(), anyString(), any(Duration.class));

        store.put(PHONE, "654321");
        when(valueOps.getAndDelete(anyString())).thenThrow(new RedisConnectionFailureException("down"));

        assertThat(store.take(PHONE)).isEqualTo("654321");
        // 取一次即失效
        assertThat(store.take(PHONE)).isNull();
    }
}