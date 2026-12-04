package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.ReviewSubmitReq;
import com.mall.security.UserContext;
import com.mall.service.review.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "商品评价-提交")
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "提交订单商品评价")
    @PostMapping
    public Result<Void> submit(@Valid @RequestBody ReviewSubmitReq req) {
        reviewService.submit(UserContext.requireUserId(), req);
        return Result.ok();
    }
}
