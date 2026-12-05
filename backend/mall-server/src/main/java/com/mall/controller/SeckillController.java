package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.Result;
import com.mall.dto.marketing.SeckillListVO;
import com.mall.dto.marketing.SeckillVO;
import com.mall.security.PublicApi;
import com.mall.service.seckill.SeckillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@PublicApi
@Tag(name = "秒杀")
@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;


    @Operation(summary = "秒杀活动列表")
    @GetMapping("/list")
    public Result<SeckillListVO> list() {
        return Result.ok(seckillService.list());
    }

    @Operation(summary = "商品当前秒杀")
    @GetMapping("/goods/{goodsId}")
    public Result<SeckillVO> activeForGoods(@PathVariable Long goodsId) {
        return Result.ok(seckillService.activeForGoods(goodsId));
    }
}
