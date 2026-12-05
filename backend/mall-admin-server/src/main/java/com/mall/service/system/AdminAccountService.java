package com.mall.service.system;

import com.mall.common.PageResult;
import com.mall.dto.system.AdminAccountReq;
import com.mall.dto.system.AdminAccountVO;

/**
 * 管理员账号维护：口令沿用 AdminAuthService 的 PBKDF2 规则。
 */
public interface AdminAccountService {

    PageResult<AdminAccountVO> page(long page, long pageSize, String keyword);

    Long save(AdminAccountReq req);

    void delete(Long id);
}
