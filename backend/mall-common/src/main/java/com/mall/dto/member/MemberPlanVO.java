package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 付费会员套餐：C 端展示与后台维护共用 */
@Schema(description = "付费会员套餐")
@Data
public class MemberPlanVO {

    @Schema(description = "主键")
    private Long id;
    @Schema(description = "套餐名称")
    private String name;
    @Schema(description = "有效期天数")
    private Integer durationDays;
    @Schema(description = "售价（分）")
    private Integer price;
    @Schema(description = "是否免运费：0 否 1 是")
    private Integer freeShipping;
    @Schema(description = "每月券包张数")
    private Integer monthlyCouponCount;
    @Schema(description = "每月券包单张面额（分）")
    private Integer monthlyCouponAmount;
    @Schema(description = "生日礼券面额（分）")
    private Integer birthdayCouponAmount;
    @Schema(description = "权益文案")
    private String description;
    @Schema(description = "排序号")
    private Integer sort;
    @Schema(description = "状态：1 上架 0 下架")
    private Integer status;
}