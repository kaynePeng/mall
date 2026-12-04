package com.mall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Schema(description = "创建订单入参")
@Data
public class OrderCreateReq {

    @Schema(description = "商品项列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请选择商品")
    @Valid
    private List<OrderItemReq> items;

    @Schema(description = "收货地址 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择收货地址")
    private Long addressId;

    @Schema(description = "优惠券 id")
    private Long couponId;

    @Schema(description = "买家备注")
    private String remark;
}
