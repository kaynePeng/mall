package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "积分流水")
@Data
public class PointsLogVO {

    @Schema(description = "流水 id")
    private String id;
    @Schema(description = "积分变动，正数入账、负数出账")
    private Integer changePoints;
    @Schema(description = "类型：earn 支付赠送 / spend 下单抵扣 / refund 关单退回")
    private String type;
    @Schema(description = "说明")
    private String remark;
    @Schema(description = "发生时间")
    private LocalDateTime createTime;
}
