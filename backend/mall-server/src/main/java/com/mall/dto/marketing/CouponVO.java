package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "优惠券")
@Data
public class CouponVO {

    @Schema(description = "券 id")
    private String id;

    @Schema(description = "券名称")
    private String title;

    @Schema(description = "抵扣金额（分）")
    private Integer discount;

    @Schema(description = "使用门槛（分）")
    private Integer threshold;

    @Schema(description = "生效时间")
    private LocalDateTime startAt;

    @Schema(description = "失效时间")
    private LocalDateTime endAt;

    @Schema(description = "状态：valid 可用 used 已用 expired 已过期")
    private String status;
}
