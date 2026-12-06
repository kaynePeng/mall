package com.mall.entity.order;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单物流轨迹（对应 order_traces）。只追加，去重靠唯一键 order_id + trace_time + context。
 */
@Data
@TableName("order_traces")
public class OrderTrace {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "所属订单 id")
    private Long orderId;
    @Schema(description = "业务单号，便于按单排查")
    private String orderNo;
    @Schema(description = "物流单号")
    private String trackingNo;
    @Schema(description = "节点状态：collected 已揽收 transit 运输中 delivering 派送中 signed 已签收 problem 异常")
    private String state;
    @Schema(description = "轨迹描述（第三方原文）")
    private String context;
    @Schema(description = "节点时间，以快递公司为准")
    private LocalDateTime traceTime;
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建人")
    private String createdBy;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "修改人")
    private String updatedBy;
    @TableLogic
    @Schema(description = "逻辑删除：0 未删除 1 已删除")
    private Integer deleted;
}