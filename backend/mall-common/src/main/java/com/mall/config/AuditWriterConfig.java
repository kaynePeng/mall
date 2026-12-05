package com.mall.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 审计写库专用线程池。
 */
@Configuration
public class AuditWriterConfig {

    /** 审计写库执行器 Bean 名 */
    public static final String AUDIT_WRITER_EXECUTOR = "auditWriterExecutor";

    /**
     * 只提交 1 个常驻消费任务（{@code AuditFlusher.loop}）。
     *
     * <p>本线程池的<b>任务队列不承担削峰作用</b>——里面只有一个常驻任务，
     * 真正吸收峰值的是 {@code AuditFlusher} 内部的数据队列。
     */
    @Bean(name = AUDIT_WRITER_EXECUTOR)
    public ThreadPoolTaskExecutor auditWriterExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 一批一个事务，单线程即可；多线程会带来乱序和多占数据库连接
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(1);
        executor.setThreadNamePrefix("audit-log-writer-");
        executor.setDaemon(true);
        // 停机顺序由 AuditFlusher 控制：先 drain 剩余审计，再打断消费线程
        executor.setWaitForTasksToCompleteOnShutdown(false);
        executor.initialize();
        return executor;
    }
}