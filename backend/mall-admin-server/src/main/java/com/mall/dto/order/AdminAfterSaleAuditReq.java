package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "后台售后审核入参")
@Data
public class AdminAfterSaleAuditReq {

    @Schema(description = "审核 / 退款备注")
    @Size(max = 255, message = "备注最多 255 字")
    private String remark;
}
