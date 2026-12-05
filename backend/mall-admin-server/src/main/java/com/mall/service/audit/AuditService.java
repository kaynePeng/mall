package com.mall.service.audit;

import com.mall.common.PageResult;
import com.mall.dto.system.SysOperateAuditVO;

/**
 * 操作审计查询：只读表，带平台过滤（空 = 两端合计）。
 */
public interface AuditService {

    PageResult<SysOperateAuditVO> page(long page, long pageSize, String keyword, String result,
                                       String method, String platform);

    SysOperateAuditVO detail(Long id);

    /** 清理保留期之前的审计日志，保留月数来自配置 app.audit.retain-months */
    int clean();
}
