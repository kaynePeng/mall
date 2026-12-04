package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.AdminGoodsDetailVO;
import com.mall.dto.AdminGoodsReq;
import com.mall.dto.AdminGoodsVO;
import com.mall.service.goods.AdminGoodsService;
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

@Tag(name = "管理后台-商品")
@RestController
@RequestMapping("/api/admin/goods")
@RequirePerm("mall:goods")
public class AdminGoodsController {

    private final AdminGoodsService adminGoodsService;

    public AdminGoodsController(AdminGoodsService adminGoodsService) {
        this.adminGoodsService = adminGoodsService;
    }

    @Operation(summary = "商品分页列表（含已下架）")
    @GetMapping("/list")
    public Result<PageResult<AdminGoodsVO>> page(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int pageSize,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Long categoryId,
                                                 @RequestParam(required = false) Integer status) {
        return Result.ok(adminGoodsService.page(page, Math.min(pageSize, 100), keyword, categoryId, status));
    }

    @Operation(summary = "商品详情（编辑态）")
    @GetMapping("/{id}")
    public Result<AdminGoodsDetailVO> detail(@PathVariable Long id) {
        return Result.ok(adminGoodsService.detail(id));
    }

    @Operation(summary = "新增或编辑商品")
    @PostMapping
    public Result<Long> save(@Valid @RequestBody AdminGoodsReq req) {
        return Result.ok(adminGoodsService.save(req));
    }

    @Operation(summary = "上下架")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminGoodsService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除商品（逻辑删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminGoodsService.delete(id);
        return Result.ok();
    }
}




