package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "发送短信验证码结果")
@Data
public class SmsSendVO {

    @Schema(description = "验证码有效期（秒）")
    private Integer expireSeconds;

    @Schema(description = "本地联调验证码，仅 app.sms.dev-fixed-code 配置时返回，生产为空")
    private String devCode;
}
