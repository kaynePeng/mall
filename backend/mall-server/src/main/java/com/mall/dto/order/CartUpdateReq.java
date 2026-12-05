package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Schema(description = "修改购物车入参")
@Data
public class CartUpdateReq {

    @Schema(description = "数量，不传则不修改")
    @Min(value = 1, message = "数量至少为 1")
    private Integer quantity;

    @Schema(description = "是否勾选")
    private Boolean checked;
}
