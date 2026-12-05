package com.mall.dto.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Schema(description = "近 7 日销售趋势")
@Data
public class AdminSalesDayVO {

    @Schema(description = "日期")
    private LocalDate date;
    @Schema(description = "支付订单数")
    private Long orderCount;
    @Schema(description = "销售额（分）")
    private Long amount;
}
