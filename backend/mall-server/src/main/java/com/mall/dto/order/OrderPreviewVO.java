package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 结算金额预览：算法与下单完全一致，只读不落库 */
@Schema(description = "结算金额预览")
@Data
public class OrderPreviewVO {

    @Schema(description = "商品金额合计（分）")
    private Integer totalAmount;
    @Schema(description = "会员折扣金额（分）")
    private Integer memberDiscount;
    @Schema(description = "优惠券抵扣金额（分）")
    private Integer couponDiscount;
    @Schema(description = "使用积分数")
    private Integer pointsUsed;
    @Schema(description = "积分抵扣金额（分）")
    private Integer pointsDiscount;
    @Schema(description = "运费（分），0 表示免运费")
    private Integer freight;
    @Schema(description = "优惠合计（分）：会员折扣 + 券 + 积分")
    private Integer discountAmount;
    @Schema(description = "应付金额（分）")
    private Integer payAmount;
}