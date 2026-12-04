package com.mall.service.audit.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.PageResult;
import com.mall.dto.SysOperateAuditVO;
import com.mall.entity.SysOperateAudit;
import com.mall.mapper.SysOperateAuditMapper;
import com.mall.service.audit.AuditService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作审计查询与清理（写入在 AuditInterceptor 里）。
 */
@Service
public class AuditServiceImpl implements AuditService {

    private final SysOperateAuditMapper auditMapper;

    public AuditServiceImpl(SysOperateAuditMapper auditMapper) {
        this.auditMapper = auditMapper;
    }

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

    /** 物理删除 months 个月前的记录（日志表没有逻辑删除） */
    public int cleanBefore(int months) {
        return auditMapper.delete(new LambdaQueryWrapper<SysOperateAudit>()
                .lt(SysOperateAudit::getCreateTime, LocalDateTime.now().minusMonths(months)));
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
