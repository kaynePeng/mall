package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.BannerVO;
import com.mall.dto.CategoryVO;
import com.mall.dto.GoodsDetailVO;
import com.mall.dto.GoodsVO;
import com.mall.security.PublicApi;
import com.mall.service.goods.GoodsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品浏览接口：未登录可访问（@PublicApi），路径与前端 src/api/goods.ts 一一对应。
 */
@PublicApi
@Tag(name = "商品")
@RestController
@RequestMapping("/api")
public class GoodsController {

    private final GoodsService goodsService;

    public GoodsController(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    @Operation(summary = "首页轮播")
    @GetMapping("/home/banners")
    public Result<List<BannerVO>> listBanners() {
        return Result.ok(goodsService.listBanners());
    }

    @Operation(summary = "商品分类")
    @GetMapping("/category/list")
    public Result<List<CategoryVO>> listCategories() {
        return Result.ok(goodsService.listCategories());
    }

    @Operation(summary = "商品分页列表")
    @GetMapping("/goods/list")
    public Result<PageResult<GoodsVO>> pageGoods(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int pageSize,
                                                 @RequestParam(required = false) Long categoryId,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) String sort,
                                                 @RequestParam(required = false) Integer minPrice,
                                                 @RequestParam(required = false) Integer maxPrice,
                                                 @RequestParam(defaultValue = "false") boolean onlyStock) {
        return Result.ok(goodsService.pageGoods(page, Math.min(pageSize, 100), categoryId, keyword,
                sort, minPrice, maxPrice, onlyStock));
    }

    @Operation(summary = "商品详情")
    @GetMapping("/goods/{id}")
    public Result<GoodsDetailVO> detail(@PathVariable Long id) {
        return Result.ok(goodsService.detail(id));
    }
}
