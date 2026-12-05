package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "后台订单备注入参")
@Data
public class AdminOrderRemarkReq {

    @Schema(description = "后台备注")
    @Size(max = 255, message = "备注最多 255 字")
    private String adminRemark;
}
