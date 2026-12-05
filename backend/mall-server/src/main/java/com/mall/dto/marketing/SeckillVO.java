package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "秒杀活动商品")
@Data
public class SeckillVO {

    @Schema(description = "活动 id")
    private String id;
    @Schema(description = "商品 id")
    private String goodsId;
    @Schema(description = "规格 id，为空表示不限规格")
    private String skuId;
    @Schema(description = "商品名称")
    private String name;
    @Schema(description = "商品封面")
    private String cover;
    @Schema(description = "规格名称")
    private String spec;
    @Schema(description = "商品原展示价（分）")
    private Integer originalPrice;
    @Schema(description = "秒杀价（分）")
    private Integer seckillPrice;
    @Schema(description = "活动剩余库存")
    private Integer stock;
    @Schema(description = "已抢数量")
    private Integer sold;
    @Schema(description = "每人限购")
    private Integer perUserLimit;
    @Schema(description = "开始时间")
    private LocalDateTime startTime;
    @Schema(description = "结束时间")
    private LocalDateTime endTime;
    @Schema(description = "场次状态：live 进行中 / upcoming 未开始 / ended 已结束")
    private String status;
}
