package com.mall.audit;

import com.mall.config.AuditWriterConfig;
import com.mall.entity.system.SysOperateAudit;
import com.mall.mapper.system.SysOperateAuditMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 审计写库：攒批 + 独立事务 + multi-row。
 *
 * <p><b>线程模型</b>：业务线程只 {@link #offer} 入队（内存操作，微秒级）后立刻返回；
 * 一条常驻消费者线程 {@code take()} 等到数据后 {@code drainTo} 抓走瞬时积压，再用一条
 * multi-row 语句写库，把 N 次网络往返压成 1 次。低峰时来一条写一条，没有"攒够 N 条才写"的延迟。
 *
 * <p><b>不丢的策略</b>：队列有界，满了由调用方线程 {@link #writeOne} 兜底写一条；
 * 批量写入失败整批回滚后降级逐条重试（一条坏数据不拖死整批）；停机时先把队列剩余写完。
 *
 * <p><b>生命周期</b>：实现 {@link SmartLifecycle} 而不是 {@code @PostConstruct}——
 * 消费线程必须在容器启动完成后才拉起（数据源已就绪），关闭时先 drain 再让数据源销毁。
 */
@Component
public class AuditFlusher implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(AuditFlusher.class);

    /** 队列深度上限 */
    private final int queueCapacity;
    /** 单批最多条数：再大事务持有时间变长、连接占用变久 */
    private final int batchSize;
    /** 单批估算字节上限，需小于 max_allowed_packet(默认 4MB) 并留余量 */
    private final int maxBatchBytes;
    /** 停机等待在途写完的秒数 */
    private final long shutdownSeconds;

    /** 真正的缓冲在这里：削峰能力 = 本队列容量 */
    private final BlockingQueue<SysOperateAudit> queue;
    private final SysOperateAuditMapper auditMapper;
    private final TransactionTemplate txTemplate;
    private final ThreadPoolTaskExecutor worker;

    private volatile boolean running;
    /** 队列满告警的节流时间戳，避免高负载时刷屏 */
    private volatile long lastOverflowWarnAt;
    private final AtomicLong writtenCount = new AtomicLong();
    private final AtomicLong failedCount = new AtomicLong();

    /** 显式构造器：参数依赖 {@code @Value}/{@code @Qualifier}，且 queue / TransactionTemplate 由注入值派生 */
    public AuditFlusher(SysOperateAuditMapper auditMapper,
                        PlatformTransactionManager txManager,
                        @Qualifier(AuditWriterConfig.AUDIT_WRITER_EXECUTOR) ThreadPoolTaskExecutor worker,
                        @Value("${app.audit.queue-capacity:500}") int queueCapacity,
                        @Value("${app.audit.batch-size:200}") int batchSize,
                        @Value("${app.audit.max-batch-bytes:2097152}") int maxBatchBytes,
                        @Value("${app.audit.shutdown-seconds:30}") long shutdownSeconds) {
        this.worker = worker;
        this.queueCapacity = queueCapacity;
        this.batchSize = batchSize;
        this.maxBatchBytes = maxBatchBytes;
        this.shutdownSeconds = shutdownSeconds;
        this.queue = new ArrayBlockingQueue<>(queueCapacity);
        this.auditMapper = auditMapper;
        this.txTemplate = new TransactionTemplate(txManager);
        // 审计独立提交：业务事务回滚时不跟着丢，也不与业务共用事务
        this.txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 入队。返回 false 表示队列已满（或已停机），由调用方 {@link #writeOne} 兜底。 */
    public boolean offer(SysOperateAudit audit) {
        if (!running) {
            return false;
        }
        boolean accepted = queue.offer(audit);
        if (!accepted) {
            warnOverflowThrottled();
        }
        return accepted;
    }

    /** 队列满时的兜底：在调用线程写一条（独立事务，不影响业务事务） */
    public void writeOne(SysOperateAudit audit) {
        try {
            txTemplate.executeWithoutResult(status -> auditMapper.insert(prepare(audit)));
        } catch (Exception e) {
            failedCount.incrementAndGet();
            log.warn("审计兜底写入失败 uri={}", audit.getUri(), e);
        }
    }

    /** 当前积压条数（健康检查/日志用） */
    public int backlog() {
        return queue.size();
    }

    /** 周期汇总：队列是否打满、有没有持续失败，是判断要不要加容量/查库的第一个信号 */
    public void summary() {
        int backlog = queue.size();
        long failed = failedCount.get();
        if (backlog > queueCapacity / 2 || failed > 0) {
            log.warn("审计写库状态：积压 {}/{} 条 / 累计写入 {} 条 / 失败 {} 条",
                    backlog, queueCapacity, writtenCount.get(), failed);
        } else {
            log.info("审计写库状态：积压 {}/{} 条 / 累计写入 {} 条", backlog, queueCapacity, writtenCount.get());
        }
    }

    /* ==================== 生命周期 ==================== */

    @Override
    public void start() {
        running = true;
        worker.execute(this::loop);
        log.info("审计写库消费者启动：队列 {} / 批 {} / 单批上限 {} 字节", queueCapacity, batchSize, maxBatchBytes);
    }

    /**
     * 停机顺序（改这里务必按顺序走，否则会丢最后一批审计）：
     * 1. running=false —— 之后 offer 返回 false，新审计由请求线程同步写；
     * 2. shutdownNow —— 只有它能打断阻塞中的 take()，让消费线程跳出循环执行 flushRemaining；
     * 3. awaitTermination —— 等补写真正写完，超时才记日志放弃。
     */
    @Override
    public void stop() {
        if (!running) {
            return;
        }
        running = false;
        worker.getThreadPoolExecutor().shutdownNow();
        try {
            if (!worker.getThreadPoolExecutor().awaitTermination(shutdownSeconds, TimeUnit.SECONDS)) {
                int left = queue.size();
                failedCount.addAndGet(left);
                log.error("审计停机超时（{}s），仍有 {} 条未落库；累计写入 {} 条", shutdownSeconds, left, writtenCount.get());
            } else {
                log.info("审计写库消费者停止，累计写入 {} 条", writtenCount.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    /** 最晚启动（等数据源就绪）、最早停止（先 drain 再让数据源销毁） */
    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }

    /* ==================== 消费循环 ==================== */

    private void loop() {
        List<SysOperateAudit> batch = new ArrayList<>(batchSize);
        try {
            while (running) {
                try {
                    SysOperateAudit first = queue.take();
                    batch.add(first);
                    queue.drainTo(batch, batchSize - 1);
                    flush(batch);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } finally {
                    batch.clear();
                }
            }
        } finally {
            flushRemaining();
        }
    }

    /** 包内可见以便单测：把队列剩余写完 */
    void flushRemaining() {
        List<SysOperateAudit> rest = new ArrayList<>(Math.max(batchSize, queue.size()));
        queue.drainTo(rest);
        if (!rest.isEmpty()) {
            log.info("审计停机前补写 {} 条", rest.size());
            flush(rest);
        }
    }

    /** 包内可见以便单测：一批落库，失败整批回滚后降级逐条 */
    void flush(List<SysOperateAudit> batch) {
        long start = System.currentTimeMillis();
        List<List<SysOperateAudit>> chunks = split(batch);
        try {
            // 一个事务包住本次的所有语句：要么全落库，要么全回滚
            txTemplate.executeWithoutResult(status -> chunks.forEach(auditMapper::insertBatch));
            writtenCount.addAndGet(batch.size());
            log.debug("审计写入 {} 条 / {} 条语句 / {}ms / 队列 {}",
                    batch.size(), chunks.size(), System.currentTimeMillis() - start, queue.size());
        } catch (Exception e) {
            log.error("审计批量写入失败（已整批回滚），降级逐条重试，条数={}", batch.size(), e);
            batch.forEach(this::writeOne);
        }
    }

    /** 包内可见以便单测：按条数 + 估算字节切块，防止单条语句超 max_allowed_packet */
    List<List<SysOperateAudit>> split(List<SysOperateAudit> batch) {
        List<List<SysOperateAudit>> chunks = new ArrayList<>();
        List<SysOperateAudit> current = new ArrayList<>(Math.min(batch.size(), batchSize));
        long bytes = 0;
        for (SysOperateAudit audit : batch) {
            prepare(audit);
            long size = estimateBytes(audit);
            if (!current.isEmpty() && (current.size() >= batchSize || bytes + size > maxBatchBytes)) {
                chunks.add(current);
                current = new ArrayList<>(Math.min(batch.size(), batchSize));
                bytes = 0;
            }
            current.add(audit);
            bytes += size;
        }
        if (!current.isEmpty()) {
            chunks.add(current);
        }
        return chunks;
    }

    /** multi-row 语句里显式给 create_time 传 NULL 会绕过列默认值，这里兜一层 */
    static SysOperateAudit prepare(SysOperateAudit audit) {
        if (audit.getCreateTime() == null) {
            audit.setCreateTime(LocalDateTime.now());
        }
        return audit;
    }

    /** 估算一行 UTF-8 字节数：ASCII 1 字节，其余按 3 字节（中文/全角的保守上界） */
    static long estimateBytes(SysOperateAudit a) {
        return bytes(a.getPlatform()) + bytes(a.getModule()) + bytes(a.getAction()) + bytes(a.getTraceId())
                + bytes(a.getEventId()) + bytes(a.getResult()) + bytes(a.getMessage()) + bytes(a.getOperatorNo())
                + bytes(a.getOperatorName()) + bytes(a.getIp()) + bytes(a.getMethod()) + bytes(a.getUri())
                + bytes(a.getPage()) + bytes(a.getRequestParams()) + bytes(a.getResponse())
                + bytes(a.getExceptionType()) + bytes(a.getExceptionMsg()) + bytes(a.getExceptionStack());
    }

    private static long bytes(String s) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        long size = 0;
        for (int i = 0; i < s.length(); i++) {
            size += (s.charAt(i) < 0x80) ? 1 : 3;
        }
        return size;
    }

    /** 队列满告警，10 秒内只打一次 */
    private void warnOverflowThrottled() {
        long now = System.currentTimeMillis();
        if (now - lastOverflowWarnAt > 10_000) {
            lastOverflowWarnAt = now;
            log.warn("审计队列已满（{} 条），已转为调用线程同步写入；累计写入 {} 条", queueCapacity, writtenCount.get());
        }
    }
}