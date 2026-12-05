package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "订单明细项")
@Data
public class OrderItemVO {

    @Schema(description = "订单行 id")
    private String id;

    @Schema(description = "商品 id")
    private String goodsId;

    @Schema(description = "规格 id")
    private String skuId;

    @Schema(description = "下单时规格快照")
    private String spec;

    @Schema(description = "商品名称")
    private String name;

    @Schema(description = "封面")
    private String cover;

    @Schema(description = "成交单价（分）")
    private Integer price;

    @Schema(description = "数量")
    private Integer quantity;

    @Schema(description = "本行分摊实付（分），按行退款的金额上限")
    private Integer payAmount;

    @Schema(description = "本行已退款金额（分）")
    private Integer refundedAmount;

    @Schema(description = "是否已评价：1 是 0 否")
    private Integer reviewed;
}
