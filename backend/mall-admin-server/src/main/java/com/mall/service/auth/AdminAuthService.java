package com.mall.service.auth;

import com.mall.dto.AdminLoginReq;
import com.mall.dto.AdminLoginResp;
import com.mall.dto.AdminProfileVO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 管理后台登录：PBKDF2 口令校验、签发 scope=admin 的 JWT、记录登录日志。
 */
public interface AdminAuthService {

    AdminLoginResp login(AdminLoginReq req, HttpServletRequest request);

    AdminProfileVO profile(Long adminId);

    /** 启动时确保引导账号存在，仅由 AdminBootstrap 调用。 */
    void bootstrap();
}
