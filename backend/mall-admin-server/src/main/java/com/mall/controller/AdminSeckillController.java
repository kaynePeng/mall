package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.Result;
import com.mall.dto.marketing.AdminSeckillReq;
import com.mall.dto.marketing.AdminSeckillVO;
import com.mall.security.RequirePerm;
import com.mall.service.marketing.AdminSeckillService;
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

@Tag(name = "管理后台-秒杀")
@RestController
@RequestMapping("/api/admin")
@RequirePerm("mall:seckill")
@RequiredArgsConstructor
public class AdminSeckillController {

    private final AdminSeckillService adminSeckillService;


    @Operation(summary = "秒杀活动列表")
    @GetMapping("/seckills")
    public Result<List<AdminSeckillVO>> list() {
        return Result.ok(adminSeckillService.list());
    }

    @Operation(summary = "新增或编辑秒杀活动")
    @PostMapping("/seckills")
    public Result<Long> save(@Valid @RequestBody AdminSeckillReq req) {
        return Result.ok(adminSeckillService.save(req));
    }

    @Operation(summary = "启用/停用秒杀活动")
    @PutMapping("/seckills/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminSeckillService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除秒杀活动")
    @DeleteMapping("/seckills/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminSeckillService.delete(id);
        return Result.ok();
    }
}
