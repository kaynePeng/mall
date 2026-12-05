package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "后台订单明细项")
@Data
public class AdminOrderItemVO {

    @Schema(description = "商品 id")
    private String goodsId;

    @Schema(description = "规格 id")
    private String skuId;

    @Schema(description = "下单时商品名称快照")
    private String name;

    @Schema(description = "下单时规格快照")
    private String spec;

    @Schema(description = "封面")
    private String cover;

    @Schema(description = "成交单价（分）")
    private Integer price;

    @Schema(description = "数量")
    private Integer quantity;

    @Schema(description = "本行分摊实付（分）")
    private Integer payAmount;

    @Schema(description = "本行已退款金额（分）")
    private Integer refundedAmount;
}
