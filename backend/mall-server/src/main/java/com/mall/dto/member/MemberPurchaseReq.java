package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 购买会员卡：套餐与支付渠道都必填，金额由服务端按套餐取 */
@Schema(description = "购买会员卡入参")
@Data
public class MemberPurchaseReq {

    @Schema(description = "套餐 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择套餐")
    private Long planId;

    @Schema(description = "支付渠道：mp-weixin / h5", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请选择支付渠道")
    private String channel;
}