package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "后台分类")
public class AdminCategoryVO {

    @Schema(description = "分类 id")
    private Long id;

    @Schema(description = "父分类 id，0 表示一级分类")
    private Long parentId;

    @Schema(description = "分类名称")
    private String name;

    @Schema(description = "图标地址")
    private String icon;

    @Schema(description = "排序号")
    private Integer sort;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}



