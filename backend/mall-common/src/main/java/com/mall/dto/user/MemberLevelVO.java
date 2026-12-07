package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "会员等级与成长进度")
@Data
public class MemberLevelVO {

    @Schema(description = "等级：1 普通 2 银卡 3 金卡 4 钻石")
    private Integer level;
    @Schema(description = "等级名称")
    private String levelName;
    @Schema(description = "积分赠送倍率")
    private Double pointsRate;
    @Schema(description = "会员折扣×100，100 为原价")
    private Integer discountRate;
    @Schema(description = "是否免运费：0 否 1 是")
    private Integer freeShipping;
    @Schema(description = "权益文案")
    private String benefitDesc;
    @Schema(description = "累计成长值")
    private Integer growthValue;
    @Schema(description = "下一等级名称，已是最高等级为空")
    private String nextLevelName;
    @Schema(description = "下一等级所需成长值")
    private Integer nextLevelGrowth;
    @Schema(description = "当前等级内的成长进度百分比")
    private Integer growthProgress;
}
