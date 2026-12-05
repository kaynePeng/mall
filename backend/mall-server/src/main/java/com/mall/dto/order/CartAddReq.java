package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "加入购物车入参")
@Data
public class CartAddReq {

    @Schema(description = "商品 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "商品 id 不能为空")
    private Long goodsId;

    @Schema(description = "规格 id，无规格可不传")
    private Long skuId;

    @Schema(description = "数量，默认 1")
    @Min(value = 1, message = "数量至少为 1")
    private Integer quantity = 1;
}
