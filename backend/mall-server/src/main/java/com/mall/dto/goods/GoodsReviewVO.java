package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "商品评价汇总")
@Data
public class GoodsReviewVO {

    @Schema(description = "评价总数")
    private Long total;
    @Schema(description = "平均评分，保留一位小数")
    private Double average;
    @Schema(description = "最新评价")
    private List<ReviewVO> list;
}
