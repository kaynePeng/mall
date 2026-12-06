package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "订单物流轨迹")
@Data
public class OrderTraceListVO {

    @Schema(description = "轨迹节点，按时间倒序；无轨迹时为空数组")
    private List<OrderTraceVO> list = List.of();

    @Schema(description = "是否已接入该物流公司的查询服务；false 时前端只展示单号与发货信息")
    private Boolean supported = false;

    @Schema(description = "给用户看的提示，如「物流信息更新中」「今日查询额度已用完」")
    private String message;
}