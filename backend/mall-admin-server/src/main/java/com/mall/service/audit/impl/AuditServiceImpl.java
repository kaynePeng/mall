package com.mall.service.audit.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.PageResult;
import com.mall.dto.system.SysOperateAuditVO;
import com.mall.entity.system.SysOperateAudit;
import com.mall.mapper.system.SysOperateAuditMapper;
import com.mall.service.audit.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作审计查询与清理（写入在 AuditInterceptor 里）。
 */
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditServiceImpl.class);
    /** 单批删除行数：太小批次多、太大会放大大事务的副作用 */
    private static final int BATCH_SIZE = 5000;
    /** 批间停顿，给主从复制和其他写入让路 */
    private static final long PAUSE_MS = 50;
    /** 单次清理最多跑多少批（5000 × 200 = 100 万行），防止阈值配错把表刷空 */
    private static final int MAX_BATCHES = 200;

    private final SysOperateAuditMapper auditMapper;

    /** 保留月数只由配置决定，前端不再传 */
    @Value("${app.audit.retain-months:6}")
    private int retainMonths;


    public PageResult<SysOperateAuditVO> page(long page, long pageSize, String keyword, String result, String method,
                                              String platform) {
        LambdaQueryWrapper<SysOperateAudit> w = filter(keyword, result, method, platform)
                .orderByDesc(SysOperateAudit::getCreateTime)
                .orderByDesc(SysOperateAudit::getId);
        Page<SysOperateAudit> p = auditMapper.selectPage(new Page<>(page, pageSize), w);
        List<SysOperateAuditVO> list = p.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(p.getTotal(), page, pageSize, list);
    }

    public SysOperateAuditVO detail(Long id) {
        SysOperateAudit audit = id == null ? null : auditMapper.selectById(id);
        return audit == null ? null : toVO(audit);
    }

    /**
     * 物理删除保留期之前的记录（日志表没有逻辑删除），保留月数取 app.audit.retain-months。
     *
     * <p>分批删：一次几十万行会撑大 undo、长时间持锁、把主从延迟拉起来。每批 5000 行独立提交，
     * 批间让出 50ms。方法上<b>不能</b>加 {@code @Transactional}，否则整个循环又变成一个大事务。
     */
    @Override
    public int clean() {
        int months = Math.max(retainMonths, 1);
        LocalDateTime deadline = LocalDateTime.now().minusMonths(months);
        int total = 0;
        for (int round = 0; round < MAX_BATCHES; round++) {
            int deleted = auditMapper.deleteBefore(deadline, BATCH_SIZE);
            total += deleted;
            if (deleted < BATCH_SIZE) {
                log.info("审计清理完成：删除 {} 个月前的记录共 {} 条", months, total);
                return total;
            }
            if (!pause()) {
                log.warn("审计清理被中断，已删除 {} 条", total);
                return total;
            }
        }
        // 有上限兜底：万一阈值配错（比如 months=1 但数据量巨大），不至于一次把表刷空
        log.warn("审计清理达到单次上限 {} 批，已删除 {} 条，剩余记录留到下次清理",
                MAX_BATCHES, total);
        return total;
    }

    /** 批间让路，避免长时间连续持有数据库资源；返回 false 表示线程被中断 */
    private boolean pause() {
        try {
            Thread.sleep(PAUSE_MS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private LambdaQueryWrapper<SysOperateAudit> filter(String keyword, String result, String method, String platform) {
        LambdaQueryWrapper<SysOperateAudit> w = new LambdaQueryWrapper<>();
        if (platform != null && !platform.isBlank()) {
            w.eq(SysOperateAudit::getPlatform, platform);
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            w.and(q -> q.like(SysOperateAudit::getModule, k)
                    .or().like(SysOperateAudit::getAction, k)
                    .or().like(SysOperateAudit::getOperatorName, k)
                    .or().like(SysOperateAudit::getOperatorNo, k)
                    .or().like(SysOperateAudit::getTraceId, k)
                    .or().like(SysOperateAudit::getUri, k));
        }
        if (result != null && !result.isBlank()) {
            w.eq(SysOperateAudit::getResult, result);
        }
        if (method != null && !method.isBlank()) {
            w.eq(SysOperateAudit::getMethod, method);
        }
        return w;
    }

    private SysOperateAuditVO toVO(SysOperateAudit audit) {
        SysOperateAuditVO vo = new SysOperateAuditVO();
        BeanUtils.copyProperties(audit, vo);
        return vo;
    }
}
