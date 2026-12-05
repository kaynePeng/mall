package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "后台发货入参")
@Data
public class AdminShipReq {

    @Schema(description = "物流公司", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请选择物流公司")
    @Size(max = 32, message = "物流公司名称过长")
    private String company;

    @Schema(description = "物流单号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写物流单号")
    @Pattern(regexp = "^[A-Za-z0-9]{6,32}$", message = "物流单号需为 6-32 位字母或数字")
    private String trackingNo;

    @Schema(description = "发货备注")
    @Size(max = 255, message = "发货备注最多 255 字")
    private String shipRemark;
}
