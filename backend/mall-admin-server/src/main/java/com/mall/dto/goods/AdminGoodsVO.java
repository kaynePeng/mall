package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "后台商品列表行")
public class AdminGoodsVO {

    @Schema(description = "商品 id")
    private Long id;

    @Schema(description = "分类 id")
    private Long categoryId;

    @Schema(description = "分类名称")
    private String categoryName;

    @Schema(description = "商品名称")
    private String name;

    @Schema(description = "封面图")
    private String cover;

    @Schema(description = "展示价（分）")
    private Integer price;

    @Schema(description = "总库存，各规格求和")
    private Integer stock;

    @Schema(description = "已售")
    private Integer sales;

    @Schema(description = "状态：1 上架 0 下架")
    private Integer status;

    @Schema(description = "排序号")
    private Integer sort;
}



