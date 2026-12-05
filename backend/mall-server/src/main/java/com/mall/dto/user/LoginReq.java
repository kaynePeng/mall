package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Schema(description = "微信登录入参")
@Data
public class LoginReq {

    @Schema(description = "wx.login / 网页授权拿到的 code", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "code 不能为空")
    private String code;
}
