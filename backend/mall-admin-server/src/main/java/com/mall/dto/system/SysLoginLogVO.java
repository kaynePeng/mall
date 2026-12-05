package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "登录日志记录")
@Data
public class SysLoginLogVO {

    @Schema(description = "主键")
    private Long id;
    @Schema(description = "端：admin 管理后台 / mall 小程序与 H5")
    private String platform;
    @Schema(description = "登录名")
    private String username;
    @Schema(description = "姓名")
    private String realName;
    @Schema(description = "客户端 IP")
    private String ip;
    @Schema(description = "登录地点")
    private String location;
    @Schema(description = "浏览器/客户端 UA")
    private String userAgent;
    @Schema(description = "登录结果：成功/失败")
    private String result;
    @Schema(description = "结果说明/失败原因")
    private String message;
    @Schema(description = "登录时间")
    private LocalDateTime loginTime;
}