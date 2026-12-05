package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "申请售后入参")
@Data
public class AfterSaleApplyReq {

    @Schema(description = "订单 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请指定订单")
    private Long orderId;

    @Schema(description = "订单行 id：传则只退该商品，不传为整单售后")
    private Long orderItemId;

    @Schema(description = "类型：refund_only 仅退款 / return_refund 退货退款 / exchange 换货（需指定商品行）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请选择售后类型")
    @Pattern(regexp = "refund_only|return_refund|exchange", message = "售后类型不合法")
    private String type;

    @Schema(description = "原因编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请选择售后原因")
    @Size(max = 64, message = "原因过长")
    private String reason;

    @Schema(description = "补充描述")
    @Size(max = 500, message = "补充描述最多 500 字")
    private String description;

    @Schema(description = "凭证图 URL，逗号分隔")
    @Size(max = 1000, message = "凭证图过多")
    private String images;
}
