package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "操作审计记录（列表与详情共用）")
@Data
public class SysOperateAuditVO {

    @Schema(description = "主键")
    private Long id;
    @Schema(description = "端：admin 管理后台 / mall 小程序与 H5")
    private String platform;
    @Schema(description = "业务模块名称")
    private String module;
    @Schema(description = "操作类型，取 HTTP 方法")
    private String action;
    @Schema(description = "TraceId")
    private String traceId;
    @Schema(description = "本次审计事件 id")
    private String eventId;
    @Schema(description = "结果：成功/失败")
    private String result;
    @Schema(description = "结果说明/失败原因")
    private String message;
    @Schema(description = "操作人登录名")
    private String operatorNo;
    @Schema(description = "操作人姓名")
    private String operatorName;
    @Schema(description = "客户端 IP")
    private String ip;
    @Schema(description = "请求方法 GET/POST/PUT/DELETE")
    private String method;
    @Schema(description = "请求地址")
    private String uri;
    @Schema(description = "来源页面（前端 X-Current-Page 请求头）")
    private String page;
    @Schema(description = "业务 id")
    private Long businessId;
    @Schema(description = "耗时（毫秒）")
    private Long costMs;
    @Schema(description = "是否慢操作（>=2000ms）：1 是 0 否")
    private Integer slow;
    @Schema(description = "请求参数 JSON")
    private String requestParams;
    @Schema(description = "响应内容 JSON")
    private String response;
    @Schema(description = "异常类型")
    private String exceptionType;
    @Schema(description = "异常消息")
    private String exceptionMsg;
    @Schema(description = "异常堆栈")
    private String exceptionStack;
    @Schema(description = "操作时间")
    private LocalDateTime createTime;
}