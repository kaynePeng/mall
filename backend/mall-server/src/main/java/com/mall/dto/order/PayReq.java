package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "预支付入参")
@Data
public class PayReq {

    @Schema(description = "订单 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "订单 id 不能为空")
    private Long orderId;

    @Schema(description = "支付渠道：mp-weixin 小程序 JSAPI / h5 微信内 H5",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "支付渠道不能为空")
    private String channel;
}