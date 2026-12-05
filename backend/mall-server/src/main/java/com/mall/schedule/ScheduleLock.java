package com.mall.schedule;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * 定时任务的 Redis 互斥锁：多实例部署时同一轮只让一个节点执行。
 * 拿不到锁说明别的节点正在跑，本轮直接跳过；Redis 不可用时退回单实例行为
 * （被保护的任务都是幂等的，重复扫描不会算错数据）。
 */
@Component
public class ScheduleLock {

    private static final Logger log = LoggerFactory.getLogger(ScheduleLock.class);

    private static final String PREFIX = "mall:schedule:lock:";

    /** 只删自己加的锁：锁超时被别的节点抢走后，不能把别人的锁删掉 */
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;

    public ScheduleLock(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void runLocked(String name, Duration ttl, Runnable task) {
        String key = PREFIX + name;
        String token = UUID.randomUUID().toString();
        boolean acquired;
        try {
            acquired = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, token, ttl));
        } catch (RuntimeException e) {
            log.warn("获取调度锁 {} 失败，退回单实例执行：{}", key, e.getMessage());
            task.run();
            return;
        }
        if (!acquired) {
            log.debug("调度锁 {} 被其他实例持有，本轮跳过", key);
            return;
        }
        try {
            task.run();
        } finally {
            try {
                redis.execute(RELEASE, List.of(key), token);
            } catch (RuntimeException e) {
                log.warn("释放调度锁 {} 失败，等 TTL 到期自动失效：{}", key, e.getMessage());
            }
        }
    }
}