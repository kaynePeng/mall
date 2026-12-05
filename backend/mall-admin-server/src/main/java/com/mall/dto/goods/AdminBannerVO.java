package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "后台轮播")
public class AdminBannerVO {

    @Schema(description = "轮播 id")
    private Long id;

    @Schema(description = "图片地址")
    private String image;

    @Schema(description = "跳转商品 id")
    private String link;

    @Schema(description = "排序号")
    private Integer sort;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}



