package com.mall.service.auth.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.system.AdminLoginReq;
import com.mall.dto.system.AdminLoginResp;
import com.mall.dto.system.AdminProfileVO;
import com.mall.entity.system.SysAdmin;
import com.mall.mapper.system.SysAdminMapper;
import com.mall.security.AdminJwtUtil;
import com.mall.security.AdminUserContext;
import com.mall.service.audit.LoginLogService;
import com.mall.service.system.AdminPermissionService;
import com.mall.service.system.AdminUserInfo;
import com.mall.service.auth.AdminAuthService;
import com.mall.service.auth.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 管理后台登录。口令用 JDK 自带 PBKDF2 加盐摘要，不额外引 spring-security。
 */
@Service
public class AdminAuthServiceImpl implements AdminAuthService {

    private static final Logger log = LoggerFactory.getLogger(AdminAuthServiceImpl.class);

    private final SysAdminMapper adminMapper;
    private final AdminJwtUtil adminJwtUtil;
    private final AdminPermissionService adminPermissionService;
    private final LoginLogService loginLogService;
    private final String bootstrapUsername;
    private final String bootstrapPassword;

    public AdminAuthServiceImpl(SysAdminMapper adminMapper, AdminJwtUtil adminJwtUtil,
                            AdminPermissionService adminPermissionService,
                            LoginLogService loginLogService,
                            @Value("${app.admin.bootstrap-username:admin}") String bootstrapUsername,
                            @Value("${app.admin.bootstrap-password:}") String bootstrapPassword) {
        this.adminMapper = adminMapper;
        this.adminJwtUtil = adminJwtUtil;
        this.adminPermissionService = adminPermissionService;
        this.loginLogService = loginLogService;
        this.bootstrapUsername = bootstrapUsername;
        this.bootstrapPassword = bootstrapPassword;
    }

    public AdminLoginResp login(AdminLoginReq req, HttpServletRequest request) {
        SysAdmin admin = adminMapper.selectOne(new LambdaQueryWrapper<SysAdmin>()
                .eq(SysAdmin::getUsername, req.getUsername()).last("limit 1"));
        if (admin == null || !PasswordHasher.verify(req.getPassword(), admin.getPassword())) {
            loginLogService.record(request, req.getUsername(), admin == null ? null : admin.getRealName(),
                    false, "账号或口令不正确");
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号或口令不正确");
        }
        if (admin.getStatus() == null || admin.getStatus() != 1) {
            loginLogService.record(request, req.getUsername(), admin.getRealName(), false, "该账号已停用");
            throw new BusinessException(ErrorCode.USER_DISABLED, "该账号已停用");
        }
        loginLogService.record(request, admin.getUsername(), admin.getRealName(), true,
                "登录成功（角色：" + String.join(",", adminPermissionService.roleCodes(admin.getId())) + "）");
        AdminLoginResp resp = new AdminLoginResp();
        resp.setToken(adminJwtUtil.createToken(admin.getId()));
        resp.setUsername(admin.getUsername());
        resp.setRealName(admin.getRealName());
        return resp;
    }

    /** 当前登录管理员信息（前端守卫刷新后会拉一次，菜单/权限都从这里起步）；数据由 AdminPermInterceptor 装配到上下文 */
    public AdminProfileVO profile(Long adminId) {
        AdminUserInfo userInfo = AdminUserContext.require();
        AdminProfileVO vo = new AdminProfileVO();
        vo.setUsername(userInfo.getUsername());
        vo.setRealName(userInfo.getRealName());
        vo.setAdmin(userInfo.isSuperAdmin());
        vo.setPermissions(List.copyOf(userInfo.getPermissions()));
        vo.setRoles(userInfo.getRoleCodes());
        return vo;
    }

    /** 首次启动且库里没有账号时用配置口令建一个，避免手写 SQL 灌 hash */
    public void bootstrap() {
        if (bootstrapPassword == null || bootstrapPassword.isBlank()) {
            log.warn("未配置 app.admin.bootstrap-password，管理后台暂无账号");
            return;
        }
        if (adminMapper.selectCount(new LambdaQueryWrapper<SysAdmin>()) > 0) {
            return;
        }
        SysAdmin admin = new SysAdmin();
        admin.setUsername(bootstrapUsername);
        admin.setPassword(PasswordHasher.hash(bootstrapPassword));
        admin.setRealName("超级管理员");
        admin.setStatus(1);
        adminMapper.insert(admin);
        log.info("已初始化管理后台账号 username={}", bootstrapUsername);
    }
}





