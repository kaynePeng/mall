package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 付费会员收款口径：本表只统计已支付会员卡订单，未摊销 */
@Schema(description = "付费会员收款汇总")
@Data
public class MemberRevenueVO {

    @Schema(description = "生效中的会员卡数")
    private Long activeCount;
    @Schema(description = "累计收款（分），只算已支付订单")
    private Integer totalRevenue;
    @Schema(description = "本月收款（分），按支付时间归属")
    private Integer monthRevenue;
}