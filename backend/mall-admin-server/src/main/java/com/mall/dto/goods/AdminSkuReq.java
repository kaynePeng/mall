package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "后台商品规格入参")
public class AdminSkuReq {

    @Schema(description = "规格 id，新增不传")
    private Long id;

    @Schema(description = "规格名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写规格名称")
    private String spec;

    @Schema(description = "单价（分）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写规格价格")
    @Min(value = 0, message = "价格不能为负")
    private Integer price;

    @Schema(description = "库存", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写库存")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}



