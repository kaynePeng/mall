package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "登录日志看板概览")
@Data
public class LoginLogOverviewVO {

    @Schema(description = "今日登录总数")
    private Long todayTotal;
    @Schema(description = "今日成功数")
    private Long todaySuccess;
    @Schema(description = "今日失败数")
    private Long todayFail;
    @Schema(description = "今日失败率（百分比）")
    private Double todayFailRate;
    @Schema(description = "今日登录用户数")
    private Long todayUsers;
    @Schema(description = "近 7 天登录总数")
    private Long weekTotal;
    @Schema(description = "近 7 天失败数")
    private Long weekFail;
    @Schema(description = "累计登录总数")
    private Long total;
}