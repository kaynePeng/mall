package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/** 结算预览入参：和下单同一套字段，只是不需要地址与备注（不落库） */
@Schema(description = "结算预览入参")
@Data
public class OrderPreviewReq {

    @Schema(description = "商品项列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请选择商品")
    @Valid
    private List<OrderItemReq> items;

    @Schema(description = "优惠券 id")
    private Long couponId;

    @Schema(description = "秒杀活动 id")
    private Long seckillId;

    @Schema(description = "是否使用积分抵扣")
    private Boolean usePoints;
}