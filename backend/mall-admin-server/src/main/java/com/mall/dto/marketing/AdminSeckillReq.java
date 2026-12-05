package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "后台秒杀活动入参")
@Data
public class AdminSeckillReq {

    @Schema(description = "主键，新增时为空")
    private Long id;

    @Schema(description = "商品 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择商品")
    private Long goodsId;

    @Schema(description = "规格 id，为空表示不限规格")
    private Long skuId;

    @Schema(description = "秒杀价（分）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写秒杀价")
    @Min(value = 1, message = "秒杀价必须大于 0")
    private Integer seckillPrice;

    @Schema(description = "活动库存", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写活动库存")
    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;

    @Schema(description = "每人限购", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写每人限购")
    @Min(value = 1, message = "每人限购至少为 1")
    private Integer perUserLimit;

    @Schema(description = "开始时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择结束时间")
    private LocalDateTime endTime;

    @Schema(description = "排序号，越小越靠前")
    private Integer sort;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}
