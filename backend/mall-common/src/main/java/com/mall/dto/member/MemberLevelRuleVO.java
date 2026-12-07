package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "会员等级规则")
@Data
public class MemberLevelRuleVO {

    @Schema(description = "规则 id")
    private Long id;
    @Schema(description = "等级：1 普通 2 银卡 3 金卡 4 钻石")
    private Integer level;
    @Schema(description = "等级名称")
    private String name;
    @Schema(description = "累计成长值门槛")
    private Integer growthThreshold;
    @Schema(description = "积分倍率×100")
    private Integer pointsRate;
    @Schema(description = "会员折扣×100，100 为原价")
    private Integer discountRate;
    @Schema(description = "是否免运费：0 否 1 是")
    private Integer freeShipping;
    @Schema(description = "权益文案")
    private String benefitDesc;
}