package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "后台优惠券模板新增/编辑入参")
@Data
public class AdminCouponReq {

    @Schema(description = "模板 id，新增不传")
    private Long id;

    @Schema(description = "券名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写券名称")
    private String title;

    @Schema(description = "抵扣金额（分）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写抵扣金额")
    @Min(value = 1, message = "抵扣金额至少 1 分")
    private Integer discount;

    @Schema(description = "使用门槛（分），0 表示无门槛")
    @Min(value = 0, message = "门槛不能为负数")
    private Integer threshold;

    @Schema(description = "发放总量（张），0 表示不限")
    @Min(value = 0, message = "发放总量不能为负数")
    private Integer totalQty;

    @Schema(description = "每人限领张数，默认 1")
    @Min(value = 1, message = "每人限领至少 1 张")
    private Integer perUserLimit;

    @Schema(description = "生效时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择生效时间")
    private LocalDateTime startTime;

    @Schema(description = "失效时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择失效时间")
    private LocalDateTime endTime;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}
