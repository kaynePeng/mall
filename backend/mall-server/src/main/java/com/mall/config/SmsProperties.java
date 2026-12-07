package com.mall.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 短信通道配置：app.sms.provider 决定走 aliyun 还是 tencent，两套凭证各自一层。
 * enabled=false 或当前服务商凭证不全时返回 SMS_NOT_CONFIGURED，不伪造发送成功；
 * dev-fixed-code 非空时走本地固定码，不调用服务商。
 */
@Data
@ConfigurationProperties(prefix = "app.sms")
public class SmsProperties {

    /** 是否启用真实短信通道 */
    private boolean enabled;
    /** 短信服务商：aliyun（默认）/ tencent */
    private String provider = "aliyun";
    /** 本地联调固定验证码，生产必须留空 */
    private String devFixedCode;

    private Aliyun aliyun = new Aliyun();
    private Tencent tencent = new Tencent();

    /** 阿里云短信（dysmsapi RPC） */
    @Data
    public static class Aliyun {
        /** AccessKey ID，建议用只授权短信的 RAM 子账号 */
        private String accessKeyId;
        /** AccessKey Secret */
        private String accessKeySecret;
        /** 短信签名，须与控制台审核通过的名称一致 */
        private String signName;
        /** 验证码模板 CODE，模板变量固定为 ${code} */
        private String templateCode;
        /** 接入地域 */
        private String regionId = "cn-hangzhou";
        /** 服务地址，海外或专有云才需要改 */
        private String endpoint = "https://dysmsapi.aliyuncs.com";
    }

    /** 腾讯云短信（SendSms 2021-01-11） */
    @Data
    public static class Tencent {
        /** SecretId */
        private String secretId;
        /** SecretKey */
        private String secretKey;
        /** 短信应用 SdkAppId，控制台「应用管理」里 */
        private String sdkAppId;
        /** 短信签名内容 */
        private String signName;
        /** 验证码模板 ID，模板变量为 1 个 */
        private String templateId;
        /** 短信地域 */
        private String region = "ap-guangzhou";
        /** 接口地址 */
        private String endpoint = "https://sms.tencentcloudapi.com";
    }

    public boolean devMode() {
        return devFixedCode != null && !devFixedCode.isBlank();
    }

    public boolean tencent() {
        return "tencent".equalsIgnoreCase(provider);
    }

    /** 当前选中的服务商是否已配齐，未配齐一律按「短信服务尚未配置」处理 */
    public boolean channelConfigured() {
        return enabled && (tencent() ? tencentConfigured() : aliyunConfigured());
    }

    private boolean aliyunConfigured() {
        return notBlank(aliyun.accessKeyId) && notBlank(aliyun.accessKeySecret)
                && notBlank(aliyun.signName) && notBlank(aliyun.templateCode);
    }

    private boolean tencentConfigured() {
        return notBlank(tencent.secretId) && notBlank(tencent.secretKey)
                && notBlank(tencent.sdkAppId) && notBlank(tencent.signName) && notBlank(tencent.templateId);
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}