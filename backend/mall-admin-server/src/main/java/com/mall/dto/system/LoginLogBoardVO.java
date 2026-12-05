package com.mall.dto.system;

import com.mall.common.KeyCountVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "登录日志看板快照")
@Data
public class LoginLogBoardVO {

    @Schema(description = "概览统计")
    private LoginLogOverviewVO overview;
    @Schema(description = "近 14 天日期，格式 MM-dd")
    private List<String> dates;
    @Schema(description = "近 14 天每日成功次数，与 dates 一一对应")
    private List<Long> success;
    @Schema(description = "近 14 天每日失败次数，与 dates 一一对应")
    private List<Long> fail;
    @Schema(description = "今日 0-23 时各小时登录次数")
    private List<Long> hourly;
    @Schema(description = "活跃用户 Top")
    private List<KeyCountVO> topUsers;
    @Schema(description = "登录地点 Top")
    private List<KeyCountVO> topLocations;
    @Schema(description = "失败原因分布")
    private List<KeyCountVO> failReasons;
    @Schema(description = "最近失败记录")
    private List<LoginLogFailVO> recentFails;
    @Schema(description = "生成时间 yyyy-MM-dd HH:mm:ss")
    private String updatedAt;
}