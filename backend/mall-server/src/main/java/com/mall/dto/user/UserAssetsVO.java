package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "用户资产")
@Data
public class UserAssetsVO {

    @Schema(description = "可用积分")
    private Integer points;

    @Schema(description = "可用优惠券数量")
    private Integer couponCount;

    @Schema(description = "会员等级：1 普通 2 银卡 3 金卡 4 钻石")
    private Integer memberLevel;

    @Schema(description = "会员等级名称")
    private String memberLevelName;

    @Schema(description = "累计成长值")
    private Integer growthValue;

    @Schema(description = "下一等级名称，已是最高等级为空")
    private String nextLevelName;

    @Schema(description = "下一等级所需成长值")
    private Integer nextLevelGrowth;

    @Schema(description = "当前等级内成长进度百分比")
    private Integer growthProgress;

    @Schema(description = "当前等级积分赠送倍率")
    private Double pointsRate;

    @Schema(description = "会员折扣×100，100 为原价")
    private Integer discountRate;

    @Schema(description = "是否免运费：0 否 1 是")
    private Integer freeShipping;

    @Schema(description = "当前等级权益文案")
    private String benefitDesc;
}
