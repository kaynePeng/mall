package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.AdminLoginReq;
import com.mall.dto.AdminLoginResp;
import com.mall.dto.AdminProfileVO;
import com.mall.security.AdminContext;
import com.mall.service.auth.AdminAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台-登录")
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    public AdminAuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @Operation(summary = "管理员登录")
    @PostMapping("/login")
    public Result<AdminLoginResp> login(@Valid @RequestBody AdminLoginReq req, HttpServletRequest request) {
        return Result.ok(adminAuthService.login(req, request));
    }

    @Operation(summary = "当前管理员信息")
    @GetMapping("/profile")
    public Result<AdminProfileVO> profile() {
        return Result.ok(adminAuthService.profile(AdminContext.require()));
    }
}





