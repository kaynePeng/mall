package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "管理后台登录返回")
public class AdminLoginResp {

    @Schema(description = "管理端 access token")
    private String token;

    @Schema(description = "登录账号")
    private String username;

    @Schema(description = "显示名")
    private String realName;
}



