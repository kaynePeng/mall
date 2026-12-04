package com.mall.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 微信配置：凭证全部来自环境变量（application.yml 里用 ${...} 占位）。
 * enabled=false 时登录/支付接口返回明确错误码，不返回伪造结果。
 */
@Data
@ConfigurationProperties(prefix = "app.wechat")
public class WxProperties {

    /** 小程序 AppID */
    private String appId;
    /** 小程序 AppSecret */
    private String appSecret;
    /** 公众号 AppID（H5 网页授权与 H5 支付） */
    private String h5AppId;
    /** 公众号 AppSecret */
    private String h5AppSecret;
    /** 商户号 */
    private String mchId;
    /** 商户证书序列号 */
    private String mchSerialNo;
    /** 商户 API 私钥文件路径（apiclient_key.pem） */
    private String privateKeyPath;
    /** APIv3 密钥（32 位） */
    private String apiV3Key;
    /** 微信支付平台证书文件路径（用于回调验签） */
    private String platformCertPath;
    /** 支付回调地址 */
    private String notifyUrl;
    /** H5 支付完成回跳地址 */
    private String h5ReturnUrl;
    /** 是否启用真实微信能力 */
    private boolean enabled;

    public boolean loginConfigured() {
        return enabled && notBlank(appId) && notBlank(appSecret);
    }

    public boolean h5LoginConfigured() {
        return enabled && notBlank(h5AppId) && notBlank(h5AppSecret);
    }

    public boolean payConfigured() {
        return enabled && notBlank(mchId) && notBlank(mchSerialNo) && notBlank(privateKeyPath)
                && notBlank(apiV3Key);
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
