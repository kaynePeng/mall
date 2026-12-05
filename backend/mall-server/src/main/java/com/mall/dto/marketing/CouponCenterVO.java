package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 领券中心的可领券模板。金额单位均为分。
 */
@Schema(description = "领券中心可领券")
@Data
public class CouponCenterVO {

    @Schema(description = "券模板 id")
    private Long id;
    @Schema(description = "券名称")
    private String title;
    @Schema(description = "抵扣金额（分）")
    private Integer discount;
    @Schema(description = "使用门槛（分），0 表示无门槛")
    private Integer threshold;
    @Schema(description = "每人限领张数")
    private Integer perUserLimit;
    @Schema(description = "剩余张数，-1 表示不限量")
    private Integer remaining;
    @Schema(description = "当前用户是否已达领取上限")
    private Boolean claimed;
    @Schema(description = "是否已领完")
    private Boolean soldOut;
    @Schema(description = "生效时间")
    private LocalDateTime startAt;
    @Schema(description = "失效时间")
    private LocalDateTime endAt;
}