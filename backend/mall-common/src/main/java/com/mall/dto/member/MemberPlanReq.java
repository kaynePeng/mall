package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 后台修改套餐：价格与权益可随时改，对已售出的卡不追溯 */
@Schema(description = "付费会员套餐维护入参")
@Data
public class MemberPlanReq {

    @Schema(description = "套餐名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写套餐名称")
    @Size(max = 32, message = "套餐名称最多 32 个字")
    private String name;

    @Schema(description = "有效期天数", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写有效期天数")
    @Min(value = 1, message = "有效期至少 1 天")
    @Max(value = 3650, message = "有效期最多 3650 天")
    private Integer durationDays;

    @Schema(description = "售价（分）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写售价")
    @Min(value = 1, message = "售价必须大于 0")
    private Integer price;

    @Schema(description = "是否免运费：0 否 1 是")
    private Integer freeShipping;

    @Schema(description = "每月券包张数，0 表示不发")
    @Min(value = 0, message = "券包张数不能为负")
    private Integer monthlyCouponCount;

    @Schema(description = "每月券包单张面额（分）")
    @Min(value = 0, message = "券包面额不能为负")
    private Integer monthlyCouponAmount;

    @Schema(description = "生日礼券面额（分），0 表示不送")
    @Min(value = 0, message = "生日礼券面额不能为负")
    private Integer birthdayCouponAmount;

    @Schema(description = "权益文案")
    @Size(max = 200, message = "权益文案最多 200 个字")
    private String description;

    @Schema(description = "排序号")
    private Integer sort;

    @Schema(description = "状态：1 上架 0 下架")
    private Integer status;
}