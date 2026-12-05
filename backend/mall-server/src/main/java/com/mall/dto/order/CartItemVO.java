package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "购物车条目")
@Data
public class CartItemVO {

    @Schema(description = "购物车记录 id")
    private String id;

    @Schema(description = "商品 id")
    private String goodsId;

    @Schema(description = "规格 id")
    private String skuId;

    @Schema(description = "商品名称快照")
    private String name;

    @Schema(description = "封面")
    private String cover;

    @Schema(description = "规格名")
    private String spec;

    @Schema(description = "单价（分）")
    private Integer price;

    @Schema(description = "数量")
    private Integer quantity;

    @Schema(description = "可售库存，前端据此限制步进器上限")
    private Integer stock;

    @Schema(description = "是否勾选")
    private Boolean checked;
}
