package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.AdminAccountReq;
import com.mall.dto.AdminAccountVO;
import com.mall.service.system.AdminAccountService;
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

@Tag(name = "管理后台-管理员账号")
@RestController
@RequestMapping("/api/admin/accounts")
@RequirePerm("system:account")
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    public AdminAccountController(AdminAccountService adminAccountService) {
        this.adminAccountService = adminAccountService;
    }

    @Operation(summary = "账号分页列表")
    @GetMapping
    public Result<PageResult<AdminAccountVO>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long pageSize,
                                                   @RequestParam(required = false) String keyword) {
        return Result.ok(adminAccountService.page(page, pageSize, keyword));
    }

    @Operation(summary = "新增或编辑账号，返回主键")
    @PostMapping
    public Result<Long> save(@Valid @RequestBody AdminAccountReq req) {
        return Result.ok(adminAccountService.save(req));
    }

    @Operation(summary = "编辑账号（按主键）")
    @PutMapping("/{id}")
    public Result<Long> update(@PathVariable Long id, @Valid @RequestBody AdminAccountReq req) {
        req.setId(id);
        return Result.ok(adminAccountService.save(req));
    }

    @Operation(summary = "删除账号")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminAccountService.delete(id);
        return Result.ok();
    }
}




