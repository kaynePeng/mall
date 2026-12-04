package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.GoodsReviewVO;
import com.mall.security.PublicApi;
import com.mall.service.review.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@PublicApi
@Tag(name = "商品评价-列表")
@RestController
@RequestMapping("/api")
public class GoodsReviewController {

    private final ReviewService reviewService;

    public GoodsReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "商品评价列表与评分汇总")
    @GetMapping("/goods/{id}/reviews")
    public Result<GoodsReviewVO> list(@PathVariable Long id) {
        return Result.ok(reviewService.listByGoods(id));
    }
}
