package com.mall.schedule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 定时任务锁的三种走向：抢到锁执行并释放、锁被别人持有跳过、Redis 不可用退回单实例。
 */
@ExtendWith(MockitoExtension.class)
class ScheduleLockTest {

    @Mock private StringRedisTemplate redis;
    @Mock private ValueOperations<String, String> valueOps;

    private ScheduleLock lock;

    @BeforeEach
    void setUp() {
        lock = new ScheduleLock(redis);
    }

    /** 抢到锁的任务执行完自动释放锁 */
    @Test
    void runsTaskAndReleasesLockWhenAcquired() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        AtomicInteger runs = new AtomicInteger();

        lock.runLocked("order-close", Duration.ofSeconds(55), runs::incrementAndGet);

        assertThat(runs.get()).isEqualTo(1);
        verify(redis).execute(any(), any(), any());
    }

    /** 别的实例持锁时本实例跳过，定时任务不会重复跑 */
    @Test
    void skipsTaskWhenAnotherInstanceHoldsLock() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        AtomicInteger runs = new AtomicInteger();

        lock.runLocked("order-close", Duration.ofSeconds(55), runs::incrementAndGet);

        assertThat(runs.get()).isZero();
        verify(redis, never()).execute(any(), any(), any());
    }

    /** Redis 挂掉退化为单机模式，任务仍然要执行 */
    @Test
    void fallsBackToSingleInstanceWhenRedisIsDown() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenThrow(new RedisConnectionFailureException("redis down"));
        AtomicInteger runs = new AtomicInteger();

        lock.runLocked("member-level-settle", Duration.ofMinutes(10), runs::incrementAndGet);

        assertThat(runs.get()).isEqualTo(1);
    }
}