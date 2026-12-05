package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "商品规格")
@Data
public class SkuVO {

    @Schema(description = "规格 id")
    private String id;

    @Schema(description = "规格名称")
    private String spec;

    @Schema(description = "单价（分）")
    private Integer price;

    @Schema(description = "库存")
    private Integer stock;
}
