package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.AfterSaleApplyReq;
import com.mall.dto.AfterSaleVO;
import com.mall.security.UserContext;
import com.mall.service.aftersale.AfterSaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "售后")
@RestController
@RequestMapping("/api/after-sale")
public class AfterSaleController {

    private final AfterSaleService afterSaleService;

    public AfterSaleController(AfterSaleService afterSaleService) {
        this.afterSaleService = afterSaleService;
    }

    @Operation(summary = "申请售后")
    @PostMapping("/apply")
    public Result<AfterSaleVO> apply(@Valid @RequestBody AfterSaleApplyReq req) {
        return Result.ok(afterSaleService.apply(UserContext.requireUserId(), req));
    }

    @Operation(summary = "我的售后列表")
    @GetMapping("/list")
    public Result<PageResult<AfterSaleVO>> page(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(afterSaleService.page(UserContext.requireUserId(), page, Math.min(pageSize, 100)));
    }

    @Operation(summary = "售后详情")
    @GetMapping("/{id}")
    public Result<AfterSaleVO> detail(@PathVariable Long id) {
        return Result.ok(afterSaleService.detail(UserContext.requireUserId(), id));
    }
}
