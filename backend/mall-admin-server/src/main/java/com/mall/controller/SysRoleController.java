package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.SysRoleMenuReq;
import com.mall.dto.SysRoleReq;
import com.mall.dto.SysRoleVO;
import com.mall.service.system.SysRoleService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理后台-角色权限")
@RestController
@RequestMapping("/api/admin/roles")
@RequirePerm("system:role")
public class SysRoleController {

    private final SysRoleService adminRoleService;

    public SysRoleController(SysRoleService adminRoleService) {
        this.adminRoleService = adminRoleService;
    }

    /** 角色列表；onlyEnabled=true 时只返回启用角色，供账号编辑下拉使用 */
    @Operation(summary = "角色列表")
    @GetMapping
    public Result<List<SysRoleVO>> list(@RequestParam(defaultValue = "false") boolean onlyEnabled) {
        return Result.ok(onlyEnabled ? adminRoleService.listOptions() : adminRoleService.list());
    }

    @Operation(summary = "新增或编辑角色，返回主键")
    @PostMapping
    public Result<Long> save(@Valid @RequestBody SysRoleReq req) {
        return Result.ok(adminRoleService.save(req));
    }

    @Operation(summary = "编辑角色（按主键）")
    @PutMapping("/{id}")
    public Result<Long> update(@PathVariable Long id, @Valid @RequestBody SysRoleReq req) {
        req.setId(id);
        return Result.ok(adminRoleService.save(req));
    }

    @Operation(summary = "删除角色（连带清授权）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminRoleService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "角色已授权的菜单 id")
    @GetMapping("/{id}/menus")
    public Result<List<Long>> menus(@PathVariable Long id) {
        return Result.ok(adminRoleService.menuIdsOf(id));
    }

    @Operation(summary = "保存角色菜单授权（覆盖式）")
    @PutMapping("/{id}/menus")
    public Result<Void> saveMenus(@PathVariable Long id, @RequestBody SysRoleMenuReq req) {
        adminRoleService.saveMenus(id, req.getMenuIds());
        return Result.ok();
    }
}




