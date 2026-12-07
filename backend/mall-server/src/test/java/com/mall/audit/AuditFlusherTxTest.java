package com.mall.audit;

import com.mall.MallApplication;
import com.mall.entity.system.SysOperateAudit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证审计与业务事务隔离：业务回滚不能把审计带走，两条写入路径（批量 flush、兜底 writeOne）都要验。
 *
 * <p>用真实 MySQL：事务隔离这种事只能看库里的最终状态，mock 掉就没意义了。
 * 每个用例用自己的唯一标记写入、断言、删除。
 */
class AuditFlusherTxTest {

    /** 兜底路径：请求线程里直接写一条，也必须是独立事务 */
    /** 业务事务回滚时审计日志仍要留下（走独立事务） */
    @Test
    void writeOneSurvivesBusinessRollback() throws Exception {
        String marker = "TX-ONE-" + System.nanoTime();
        Db db = new Db();

        try (ConfigurableApplicationContext ctx = boot()) {
            db.capture(ctx.getEnvironment());
            AuditFlusher flusher = ctx.getBean(AuditFlusher.class);
            JdbcTemplate jdbc = ctx.getBean(JdbcTemplate.class);
            TransactionTemplate tx = ctx.getBean(TransactionTemplate.class);

            tx.executeWithoutResult(status -> {
                // 一笔"业务写"
                jdbc.update("INSERT INTO banners (image) VALUES (?)", "biz-" + marker);
                // 同一线程里顺手记审计（队列满/停机时的兜底路径就是这条）
                flusher.writeOne(audit(marker, "/test/tx/one"));
                // 业务失败回滚
                status.setRollbackOnly();
            });
        }

        assertThat(db.count("SELECT COUNT(*) FROM banners WHERE image = ?", "biz-" + marker))
                .as("业务插入应随事务回滚").isZero();
        assertThat(db.count("SELECT COUNT(*) FROM sys_operate_audits WHERE module = ?", marker))
                .as("审计走 REQUIRES_NEW，业务回滚不能带走它").isEqualTo(1);
        db.cleanup(marker);
    }

    /** 主路径：入队后由消费线程在独立事务里批量落库，同样不受业务回滚影响 */
    /** 排队刷盘的审计同样不受业务回滚影响 */
    @Test
    void queuedFlushSurvivesBusinessRollback() throws Exception {
        String marker = "TX-QUEUE-" + System.nanoTime();
        Db db = new Db();

        try (ConfigurableApplicationContext ctx = boot()) {
            db.capture(ctx.getEnvironment());
            AuditFlusher flusher = ctx.getBean(AuditFlusher.class);
            JdbcTemplate jdbc = ctx.getBean(JdbcTemplate.class);
            TransactionTemplate tx = ctx.getBean(TransactionTemplate.class);

            tx.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO banners (image) VALUES (?)", "biz-" + marker);
                assertThat(flusher.offer(audit(marker, "/test/tx/queue"))).isTrue();
                status.setRollbackOnly();
            });
            awaitAudit(db, marker, 1);
        }

        assertThat(db.count("SELECT COUNT(*) FROM banners WHERE image = ?", "biz-" + marker))
                .as("业务插入应随事务回滚").isZero();
        db.cleanup(marker);
    }

    /** 停机后 offer 必然被拒，接口线程要能自己把这条写进去 */
    /** 停机后队列拒收，但这一条仍要落库 */
    @Test
    void offerRejectedAfterStopStillPersists() throws Exception {
        String marker = "TX-STOP-" + System.nanoTime();
        Db db = new Db();

        try (ConfigurableApplicationContext ctx = boot()) {
            db.capture(ctx.getEnvironment());
            AuditFlusher flusher = ctx.getBean(AuditFlusher.class);
            flusher.stop();

            assertThat(flusher.offer(audit(marker, "/test/tx/stop"))).isFalse();
            flusher.writeOne(audit(marker, "/test/tx/stop"));
        }

        assertThat(db.count("SELECT COUNT(*) FROM sys_operate_audits WHERE module = ?", marker))
                .as("入队被拒后必须由调用线程兜底写入").isEqualTo(1);
        db.cleanup(marker);
    }

    /* ==================== 辅助 ==================== */

    private static ConfigurableApplicationContext boot() {
        // 命令行参数优先级最高：本地 8080 常被开发实例占着
        return new SpringApplicationBuilder(MallApplication.class)
                .web(WebApplicationType.SERVLET)
                .run("--server.port=0", "--spring.main.banner-mode=off");
    }

    private static SysOperateAudit audit(String module, String uri) {
        SysOperateAudit a = new SysOperateAudit();
        a.setPlatform("mall");
        a.setModule(module);
        a.setAction("TEST");
        a.setUri(uri);
        a.setResult("success");
        return a;
    }

    /** 消费线程是异步的，轮询等它写完 */
    private static void awaitAudit(Db db, String marker, int expected) throws Exception {
        for (int i = 0; i < 50; i++) {
            if (db.count("SELECT COUNT(*) FROM sys_operate_audits WHERE module = ?", marker) >= expected) {
                return;
            }
            Thread.sleep(100);
        }
        assertThat(db.count("SELECT COUNT(*) FROM sys_operate_audits WHERE module = ?", marker))
                .as("等 5 秒仍未落库").isEqualTo(expected);
    }

    /** 上下文关闭后数据源已销毁，这里用独立的 JDBC 连接核对结果 */
    private static final class Db {
        private String url;
        private String user;
        private String pwd;

        void capture(Environment env) {
            url = env.getProperty("spring.datasource.url");
            user = env.getProperty("spring.datasource.username");
            pwd = env.getProperty("spring.datasource.password");
        }

        int count(String sql, String param) throws SQLException {
            try (Connection c = DriverManager.getConnection(url, user, pwd);
                 PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, param);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        }

        void cleanup(String marker) throws SQLException {
            try (Connection c = DriverManager.getConnection(url, user, pwd)) {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM sys_operate_audits WHERE module = ?")) {
                    ps.setString(1, marker);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM banners WHERE image = ?")) {
                    ps.setString(1, "biz-" + marker);
                    ps.executeUpdate();
                }
            }
        }
    }
}