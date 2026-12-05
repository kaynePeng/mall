package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "后台换货发货入参")
@Data
public class AdminAfterSaleShipReq {

    @Schema(description = "物流公司", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写物流公司")
    @Size(max = 32, message = "物流公司过长")
    private String company;

    @Schema(description = "物流单号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写物流单号")
    @Size(max = 64, message = "物流单号过长")
    private String trackingNo;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注最多 255 字")
    private String remark;
}