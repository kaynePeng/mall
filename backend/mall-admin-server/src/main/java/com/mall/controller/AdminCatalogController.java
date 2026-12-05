package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.Result;
import com.mall.dto.goods.AdminBannerReq;
import com.mall.dto.goods.AdminBannerVO;
import com.mall.dto.goods.AdminCategoryReq;
import com.mall.dto.goods.AdminCategoryVO;
import com.mall.service.catalog.AdminCatalogService;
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

@Tag(name = "管理后台-分类与轮播")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminCatalogController {

    private final AdminCatalogService adminCatalogService;


    @RequirePerm("mall:category")
    @Operation(summary = "分类列表（含停用）")
    @GetMapping("/category/list")
    public Result<List<AdminCategoryVO>> listCategories() {
        return Result.ok(adminCatalogService.listCategories());
    }

    @RequirePerm("mall:category")
    @Operation(summary = "新增或编辑分类")
    @PostMapping("/category")
    public Result<Long> saveCategory(@Valid @RequestBody AdminCategoryReq req) {
        return Result.ok(adminCatalogService.saveCategory(req));
    }

    @RequirePerm("mall:category")
    @Operation(summary = "启用/停用分类")
    @PutMapping("/category/{id}/status")
    public Result<Void> updateCategoryStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminCatalogService.updateCategoryStatus(id, status);
        return Result.ok();
    }

    @RequirePerm("mall:category")
    @Operation(summary = "删除分类")
    @DeleteMapping("/category/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        adminCatalogService.deleteCategory(id);
        return Result.ok();
    }

    @RequirePerm("mall:banner")
    @Operation(summary = "轮播列表（含停用）")
    @GetMapping("/banner/list")
    public Result<List<AdminBannerVO>> listBanners() {
        return Result.ok(adminCatalogService.listBanners());
    }

    @RequirePerm("mall:banner")
    @Operation(summary = "新增或编辑轮播")
    @PostMapping("/banner")
    public Result<Long> saveBanner(@Valid @RequestBody AdminBannerReq req) {
        return Result.ok(adminCatalogService.saveBanner(req));
    }

    @RequirePerm("mall:banner")
    @Operation(summary = "启用/停用轮播")
    @PutMapping("/banner/{id}/status")
    public Result<Void> updateBannerStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminCatalogService.updateBannerStatus(id, status);
        return Result.ok();
    }

    @RequirePerm("mall:banner")
    @Operation(summary = "删除轮播")
    @DeleteMapping("/banner/{id}")
    public Result<Void> deleteBanner(@PathVariable Long id) {
        adminCatalogService.deleteBanner(id);
        return Result.ok();
    }
}





