package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "最近失败登录")
@Data
public class LoginLogFailVO {

    @Schema(description = "端：admin 管理后台 / mall 小程序与 H5")
    private String platform;
    @Schema(description = "登录时间")
    private LocalDateTime loginTime;
    @Schema(description = "登录名")
    private String username;
    @Schema(description = "姓名")
    private String realName;
    @Schema(description = "客户端 IP")
    private String ip;
    @Schema(description = "登录地点")
    private String location;
    @Schema(description = "失败原因")
    private String message;
}