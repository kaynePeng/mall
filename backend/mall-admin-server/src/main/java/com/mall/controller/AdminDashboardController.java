package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.AdminDashboardVO;
import com.mall.security.RequirePerm;
import com.mall.service.dashboard.AdminDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台-经营看板")
@RestController
@RequestMapping("/api/admin/dashboard")
@RequirePerm("mall:dashboard")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @Operation(summary = "经营数据总览")
    @GetMapping
    public Result<AdminDashboardVO> overview() {
        return Result.ok(adminDashboardService.overview());
    }
}
