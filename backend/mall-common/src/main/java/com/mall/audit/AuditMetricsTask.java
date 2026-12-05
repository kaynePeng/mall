package com.mall.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 审计写库的周期汇总：每 5 分钟打一行积压/写入/失败，队列快满时升成 warn。
 * 不引入监控系统，靠日志就能看出「审计队列是不是被业务高峰打满了」。
 */
@Component
@RequiredArgsConstructor
public class AuditMetricsTask {

    private final AuditFlusher flusher;

    @Scheduled(fixedDelay = 300_000, initialDelay = 300_000)
    public void logSummary() {
        flusher.summary();
    }
}