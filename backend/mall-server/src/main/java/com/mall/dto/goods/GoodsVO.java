package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "商品列表项")
@Data
public class GoodsVO {

    @Schema(description = "商品 id")
    private String id;

    @Schema(description = "商品名称")
    private String name;

    @Schema(description = "封面图")
    private String cover;

    @Schema(description = "展示价（分）")
    private Integer price;

    @Schema(description = "划线价（分）")
    private Integer originPrice;

    @Schema(description = "已售数量")
    private Integer sales;

    @Schema(description = "标签列表")
    private List<String> tags;
}
