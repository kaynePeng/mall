package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "管理后台登录入参")
public class AdminLoginReq {

    @Schema(description = "登录账号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请输入账号")
    private String username;

    @Schema(description = "登录口令", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请输入口令")
    private String password;
}



