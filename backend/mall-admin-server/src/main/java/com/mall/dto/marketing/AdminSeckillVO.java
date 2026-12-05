package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "后台秒杀活动")
@Data
public class AdminSeckillVO {

    @Schema(description = "活动 id")
    private String id;
    @Schema(description = "商品 id")
    private String goodsId;
    @Schema(description = "商品名称")
    private String goodsName;
    @Schema(description = "商品展示价（分）")
    private Integer goodsPrice;
    @Schema(description = "规格 id")
    private String skuId;
    @Schema(description = "规格名称")
    private String skuSpec;
    @Schema(description = "秒杀价（分）")
    private Integer seckillPrice;
    @Schema(description = "剩余库存")
    private Integer stock;
    @Schema(description = "已抢数量")
    private Integer sold;
    @Schema(description = "每人限购")
    private Integer perUserLimit;
    @Schema(description = "开始时间")
    private LocalDateTime startTime;
    @Schema(description = "结束时间")
    private LocalDateTime endTime;
    @Schema(description = "排序号")
    private Integer sort;
    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
    @Schema(description = "场次：live 进行中 / upcoming 未开始 / ended 已结束")
    private String phase;
}
