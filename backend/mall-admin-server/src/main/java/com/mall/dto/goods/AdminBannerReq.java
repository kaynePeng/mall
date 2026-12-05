package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "后台轮播新增/编辑入参")
public class AdminBannerReq {

    @Schema(description = "轮播 id，新增不传")
    private Long id;

    @Schema(description = "图片地址", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请上传轮播图")
    private String image;

    @Schema(description = "跳转商品 id，可空")
    private String link;

    @Schema(description = "排序号，越小越靠前")
    private Integer sort;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}



