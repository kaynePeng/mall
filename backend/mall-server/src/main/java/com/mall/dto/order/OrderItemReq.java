package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "下单商品项")
@Data
public class OrderItemReq {

    @Schema(description = "商品 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "商品 id 不能为空")
    private Long goodsId;

    @Schema(description = "规格 id")
    private Long skuId;

    @Schema(description = "数量", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    private Integer quantity;
}
