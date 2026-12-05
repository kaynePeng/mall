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

    int cleanBefore(int months);
}
