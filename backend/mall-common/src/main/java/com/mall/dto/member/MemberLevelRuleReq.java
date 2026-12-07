package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 等级固定 1~4，后台只能改门槛与权益，不能增删等级 */
@Schema(description = "会员等级规则修改入参")
@Data
public class MemberLevelRuleReq {

    @Schema(description = "等级名称")
    @NotBlank(message = "等级名称不能为空")
    @Size(max = 32, message = "等级名称最多 32 个字")
    private String name;
    @Schema(description = "累计成长值门槛")
    @NotNull(message = "成长值门槛不能为空")
    @Min(value = 0, message = "成长值门槛不能为负")
    private Integer growthThreshold;
    @Schema(description = "积分倍率×100，100~500")
    @NotNull(message = "积分倍率不能为空")
    @Min(value = 100, message = "积分倍率不能低于 1 倍")
    @Max(value = 500, message = "积分倍率最高 5 倍")
    private Integer pointsRate;
    @Schema(description = "会员折扣×100，1~100，100 为原价")
    @NotNull(message = "会员折扣不能为空")
    @Min(value = 1, message = "折扣不能低于 0.01 折")
    @Max(value = 100, message = "折扣最高 100（不打折）")
    private Integer discountRate;
    @Schema(description = "是否免运费：0 否 1 是")
    @NotNull(message = "免邮标记不能为空")
    @Min(value = 0, message = "免邮标记只能是 0 或 1")
    @Max(value = 1, message = "免邮标记只能是 0 或 1")
    private Integer freeShipping;
    @Schema(description = "权益文案")
    @Size(max = 200, message = "权益文案最多 200 个字")
    private String benefitDesc;
}