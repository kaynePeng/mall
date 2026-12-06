package com.mall.express;

import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 每日回源配额：免费档按「次」计费，进程内计数即可。
 * shortcut: 单机计数，多实例各算各的、重启归零；量上来后换成 Redis 计数。
 */
@Component
public class ExpressQuota {

    private final int limit;
    private LocalDate currentDay = LocalDate.now();
    private int used;

    public ExpressQuota(ExpressProperties properties) {
        this.limit = Math.max(properties.getDailyQuota(), 0);
    }

    public synchronized boolean tryAcquire() {
        LocalDate today = LocalDate.now();
        if (!today.equals(currentDay)) {
            currentDay = today;
            used = 0;
        }
        if (used >= limit) {
            return false;
        }
        used++;
        return true;
    }
}