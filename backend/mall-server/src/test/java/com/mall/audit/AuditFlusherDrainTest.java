package com.mall.audit;

import com.mall.MallApplication;
import com.mall.entity.system.SysOperateAudit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证审计异步写库的"停机不丢"：队列里还没落库的数据，Spring 上下文关闭时必须被 drain 写完。
 *
 * <p>走真实 MySQL（本地 dev 配置），不用 mock：这里要验的正是"关上下文那一刻队列里剩下的东西有没有进库"，
 * mock 掉数据源就验不到。用例自己写入、自己删除，用 module 上的唯一标记隔离。
 */
class AuditFlusherDrainTest {

    private static final int COUNT = 50;

    /** 应用停机时先把队列里没落库的审计日志写完 */
    @Test
    void shutdownDrainsQueuedAudits() throws Exception {
        String marker = "DRAIN-" + System.nanoTime();
        String url;
        String user;
        String pwd;
        int backlogAtClose;

        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MallApplication.class)
                .web(WebApplicationType.SERVLET)
                // 命令行参数优先级最高：本地 8080 常被开发用的实例占着，这里必须用随机端口
                .run("--server.port=0", "--spring.main.banner-mode=off")) {
            Environment env = ctx.getEnvironment();
            url = env.getProperty("spring.datasource.url");
            user = env.getProperty("spring.datasource.username");
            pwd = env.getProperty("spring.datasource.password");

            AuditFlusher flusher = ctx.getBean(AuditFlusher.class);
            assertThat(flusher.isRunning()).as("消费线程已随容器启动").isTrue();

            for (int i = 0; i < COUNT; i++) {
                SysOperateAudit audit = new SysOperateAudit();
                audit.setPlatform("mall");
                audit.setModule(marker);
                audit.setAction("TEST");
                audit.setUri("/test/drain/" + i);
                audit.setResult("success");
                assertThat(flusher.offer(audit)).as("队列未满时入队成功").isTrue();
            }
            // 消费者是异步的，这里可能已经写掉一部分，剩下的必须在 close() 里被 drain
            backlogAtClose = flusher.backlog();
            System.out.println("[drain-test] 入队 " + COUNT + " 条，close 前仍在队列 " + backlogAtClose + " 条");
        }

        // 上下文已关闭 -> stop() 先 drain 再停机，一条都不能少
        assertThat(countByModule(url, user, pwd, marker))
                .as("停机前队列中未落库的审计也要写入")
                .isEqualTo(COUNT);
        deleteByModule(url, user, pwd, marker);
    }

    private static int countByModule(String url, String user, String pwd, String marker) throws SQLException {
        try (Connection c = DriverManager.getConnection(url, user, pwd);
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM sys_operate_audits WHERE module = ?")) {
            ps.setString(1, marker);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static void deleteByModule(String url, String user, String pwd, String marker) throws SQLException {
        try (Connection c = DriverManager.getConnection(url, user, pwd);
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM sys_operate_audits WHERE module = ?")) {
            ps.setString(1, marker);
            ps.executeUpdate();
        }
    }
}