package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "商品分类")
@Data
public class CategoryVO {

    @Schema(description = "分类 id")
    private String id;

    @Schema(description = "分类名")
    private String name;

    @Schema(description = "图标")
    private String icon;

    @Schema(description = "二级分类")
    private List<CategoryVO> children;
}
