package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "运费规则，前端只用于展示预估运费，实收以下单结果为准")
@Data
public class FreightRuleVO {

    @Schema(description = "固定运费（分），商品金额未达免邮门槛时收取")
    private Integer fee;

    @Schema(description = "免邮门槛（分），商品金额达到该值免运费")
    private Integer freeThreshold;
}