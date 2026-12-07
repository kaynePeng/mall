package com.mall.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 短信通道配置：默认走阿里云短信（dysmsapi）。
 * enabled=false 或凭证不全时接口返回 SMS_NOT_CONFIGURED，不伪造发送成功；
 * dev-fixed-code 非空时走本地固定码，不调用服务商。
 */
@Data
@ConfigurationProperties(prefix = "app.sms")
public class SmsProperties {

    /** 是否启用真实短信通道 */
    private boolean enabled;
    /** 本地联调固定验证码，生产必须留空 */
    private String devFixedCode;
    /** 阿里云 AccessKey ID（建议用只授权短信的 RAM 子账号） */
    private String accessKeyId;
    /** 阿里云 AccessKey Secret */
    private String accessKeySecret;
    /** 短信签名，须与控制台审核通过的名称一致 */
    private String signName;
    /** 验证码模板 CODE，模板变量固定为 ${code} */
    private String templateCode;
    /** 接入地域 */
    private String regionId = "cn-hangzhou";
    /** 服务地址，海外或专有云才需要改 */
    private String endpoint = "https://dysmsapi.aliyuncs.com";

    public boolean devMode() {
        return devFixedCode != null && !devFixedCode.isBlank();
    }

    public boolean aliyunConfigured() {
        return enabled && notBlank(accessKeyId) && notBlank(accessKeySecret)
                && notBlank(signName) && notBlank(templateCode);
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}