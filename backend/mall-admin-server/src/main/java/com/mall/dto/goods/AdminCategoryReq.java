package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "后台分类新增/编辑入参")
public class AdminCategoryReq {

    @Schema(description = "分类 id，新增不传")
    private Long id;

    @Schema(description = "分类名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写分类名称")
    private String name;

    @Schema(description = "父分类 id，0 或空表示一级分类")
    private Long parentId;

    @Schema(description = "图标地址，可空")
    private String icon;

    @Schema(description = "排序号，越小越靠前")
    private Integer sort;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}



