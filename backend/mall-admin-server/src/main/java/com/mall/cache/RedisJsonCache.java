package com.mall.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Redis JSON 缓存的最小封装：读写都自带降级（缓存故障只记 warn，回源由调用方负责）。
 * TTL 带随机抖动，避免大量键同时写入后周期性一起过期。
 */
@Component
@RequiredArgsConstructor
public class RedisJsonCache {

    private static final Logger log = LoggerFactory.getLogger(RedisJsonCache.class);

    /** 抖动上限（秒）：键的实际寿命是 ttl + [0, 60) */
    private static final int JITTER_SECONDS = 60;

    /** 同时回源的线程上限：缓存集体失效时靠它兜住数据库，超了就直接降级 */
    private static final int MAX_RELOAD_IN_FLIGHT = 8;

    /** 等待别人回源的时长，超时按未命中处理，不把请求吊死 */
    private static final long RELOAD_WAIT_MILLIS = 3000;

    /** 正在回源的 key -> 完成信号，用于把同一 key 的并发回源收敛成一个 */
    private final ConcurrentHashMap<String, CompletableFuture<Void>> loading = new ConcurrentHashMap<>();
    private final AtomicInteger reloading = new AtomicInteger();

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;


    /**
     * 读缓存，未命中才回源并写回。同一 key 同时只有一个线程真正查库（单飞），
     * 其余线程等它写完自己再读一次缓存——Redis 重启或全量失效时，避免上万并发一起打穿 MySQL。
     */
    public <T> T getOrLoad(String key, Class<T> type, Duration ttl, Supplier<T> loader) {
        T cached = get(key, type);
        if (cached != null) {
            return cached;
        }
        CompletableFuture<Void> mine = new CompletableFuture<>();
        CompletableFuture<Void> running = loading.putIfAbsent(key, mine);
        if (running != null) {
            try {
                running.get(RELOAD_WAIT_MILLIS, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                log.warn("等待回源超时，按未命中处理 key={} msg={}", key, e.getMessage());
            }
            return get(key, type);
        }
        try {
            if (reloading.incrementAndGet() > MAX_RELOAD_IN_FLIGHT) {
                log.warn("回源并发超过上限，本次不查库直接降级 key={} limit={}", key, MAX_RELOAD_IN_FLIGHT);
                return null;
            }
            try {
                T value = loader.get();
                if (value != null) {
                    put(key, value, ttl);
                }
                return value;
            } finally {
                reloading.decrementAndGet();
            }
        } finally {
            loading.remove(key, mine);
            mine.complete(null);
        }
    }


    /** 未命中、内容损坏、Redis 不可用都返回 null，调用方据此回源 */
    public <T> T get(String key, Class<T> type) {
        String json;
        try {
            json = redis.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("读取缓存失败，回源处理 key={} msg={}", key, e.getMessage());
            return null;
        }
        return parse(json, type, key);
    }

    /** 一次 MGET 读多个键；返回与 keys 等长的列表，未命中的位置是 null */
    public <T> List<T> getAll(List<String> keys, Class<T> type) {
        if (keys.isEmpty()) {
            return List.of();
        }
        List<String> values;
        try {
            values = redis.opsForValue().multiGet(keys);
        } catch (Exception e) {
            log.warn("批量读取缓存失败，全部回源 count={} msg={}", keys.size(), e.getMessage());
            return Collections.nCopies(keys.size(), null);
        }
        if (values == null) {
            return Collections.nCopies(keys.size(), null);
        }
        List<T> result = new ArrayList<>(keys.size());
        for (int i = 0; i < keys.size(); i++) {
            result.add(parse(values.get(i), type, keys.get(i)));
        }
        return result;
    }

    public void put(String key, Object value, Duration ttl) {
        try {
            Duration actual = ttl.plusSeconds(ThreadLocalRandom.current().nextInt(JITTER_SECONDS));
            redis.opsForValue().set(key, objectMapper.writeValueAsString(value), actual);
        } catch (Exception e) {
            // 写失败不影响本次请求，下次仍会回源
            log.warn("写入缓存失败 key={} msg={}", key, e.getMessage());
        }
    }

    public void delete(String key) {
        try {
            redis.delete(key);
        } catch (Exception e) {
            log.warn("删除缓存失败，等待 TTL 过期 key={} msg={}", key, e.getMessage());
        }
    }

    /** 按前缀批量删除；SCAN 不阻塞 Redis，键量级在几千以内足够用 */
    public void deleteByPrefix(String prefix) {
        try (Cursor<String> cursor = redis.scan(ScanOptions.scanOptions()
                .match(prefix + "*")
                .count(200)
                .build())) {
            List<String> keys = cursor.stream().toList();
            if (!keys.isEmpty()) {
                redis.delete(keys);
            }
        } catch (Exception e) {
            log.warn("按前缀清理缓存失败，等待 TTL 过期 prefix={} msg={}", prefix, e.getMessage());
        }
    }

    private <T> T parse(String json, Class<T> type, String key) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            // 模型改过字段或写入脏值：删掉重新建，避免每次解析都失败
            log.warn("缓存内容无法解析，已清除 key={} msg={}", key, e.getMessage());
            delete(key);
            return null;
        }
    }
}