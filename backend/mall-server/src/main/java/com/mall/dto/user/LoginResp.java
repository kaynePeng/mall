package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "登录结果")
@Data
public class LoginResp {

    @Schema(description = "访问令牌，放 Authorization: Bearer")
    private String token;

    @Schema(description = "当前端 openid（小程序或公众号）")
    private String openid;

    @Schema(description = "开放平台 unionid，两端归一依据")
    private String unionid;

    @Schema(description = "登录手机号（手机号登录时返回）")
    private String phone;

    @Schema(description = "是否本次新注册")
    private Boolean isNewUser;
}
