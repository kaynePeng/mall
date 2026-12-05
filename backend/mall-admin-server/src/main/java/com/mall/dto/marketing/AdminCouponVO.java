package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "后台优惠券模板")
@Data
public class AdminCouponVO {

    @Schema(description = "模板 id")
    private Long id;
    @Schema(description = "券名称")
    private String title;
    @Schema(description = "抵扣金额（分）")
    private Integer discount;
    @Schema(description = "使用门槛（分）")
    private Integer threshold;
    @Schema(description = "发放总量（张），0 表示不限")
    private Integer totalQty;
    @Schema(description = "每人限领张数")
    private Integer perUserLimit;
    @Schema(description = "生效时间")
    private LocalDateTime startTime;
    @Schema(description = "失效时间")
    private LocalDateTime endTime;
    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
    @Schema(description = "已发放张数")
    private Long issuedCount;
}
