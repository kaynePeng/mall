package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "物流轨迹节点")
@Data
public class OrderTraceVO {

    @Schema(description = "节点状态：collected 已揽收 transit 运输中 delivering 派送中 signed 已签收 problem 异常")
    private String state;

    @Schema(description = "节点状态文案")
    private String stateText;

    @Schema(description = "轨迹描述（快递公司原文）")
    private String context;

    @Schema(description = "节点时间")
    private LocalDateTime traceTime;
}