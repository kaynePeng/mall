package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.AdminMenuReq;
import com.mall.dto.AdminMenuVO;
import com.mall.security.AdminContext;
import com.mall.service.system.AdminPermissionService;
import com.mall.service.system.SysMenuService;
import com.mall.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理后台-菜单")
@RestController
@RequestMapping("/api/admin/menus")
public class SysMenuController {

    private final SysMenuService adminMenuService;
    private final AdminPermissionService adminPermissionService;

    public SysMenuController(SysMenuService adminMenuService, AdminPermissionService adminPermissionService) {
        this.adminMenuService = adminMenuService;
        this.adminPermissionService = adminPermissionService;
    }

    /** 菜单树：前端据此注册动态路由 + 渲染侧栏（只含启用项） */
    @Operation(summary = "启用菜单树（路由与侧栏）")
    @GetMapping
    public Result<List<AdminMenuVO>> tree() {
        // 按当前管理员的角色授权过滤，超级管理员不限
        return Result.ok(adminMenuService.tree(
                adminPermissionService.allowedMenuIds(adminPermissionService.requireAdmin(AdminContext.get()).getId())));
    }

    @RequirePerm("system:menu")
    @Operation(summary = "全部菜单树（菜单管理页，含停用项）")
    @GetMapping("/tree")
    public Result<List<AdminMenuVO>> adminTree() {
        return Result.ok(adminMenuService.adminTree());
    }

    @RequirePerm("system:menu")
    @Operation(summary = "新增或编辑菜单，返回主键")
    @PostMapping
    public Result<Long> save(@Valid @RequestBody AdminMenuReq req) {
        return Result.ok(adminMenuService.save(req));
    }

    @RequirePerm("system:menu")
    @Operation(summary = "编辑菜单（按主键）")
    @PutMapping("/{id}")
    public Result<Long> update(@PathVariable Long id, @Valid @RequestBody AdminMenuReq req) {
        req.setId(id);
        return Result.ok(adminMenuService.save(req));
    }

    @RequirePerm("system:menu")
    @Operation(summary = "删除菜单（有子菜单时拒绝）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminMenuService.delete(id);
        return Result.ok();
    }
}





