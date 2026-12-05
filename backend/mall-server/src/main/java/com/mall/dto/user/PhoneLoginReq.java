package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Schema(description = "手机号验证码登录入参")
@Data
public class PhoneLoginReq {

    @Schema(description = "手机号")
    @NotBlank(message = "请输入手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "短信验证码")
    @NotBlank(message = "请输入验证码")
    private String code;
}
