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
    /** 微信支付平台证书文件路径（用于回调验签）；与公钥模式二选一 */
    private String platformCertPath;
    /** 微信支付公钥文件路径（公钥模式，新商户默认给公钥） */
    private String publicKeyPath;
    /** 微信支付公钥 ID（公钥模式必填，回调头 Wechatpay-Serial 带的就是它） */
    private String publicKeyId;
    /** 支付回调地址 */
    private String notifyUrl;
    /** 退款结果回调地址；留空时按支付回调地址把 /notify 换成 /refund-notify */
    private String refundNotifyUrl;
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

    /**
     * 支付与退款链路是否可用。验签材料（平台证书或公钥）和回调地址都必须是齐的：
     * 只配了私钥能发出退款，但回调验签必然失败，单子会永远停在退款中，不如这里直接拦住。
     */
    public boolean payConfigured() {
        return enabled && notBlank(mchId) && notBlank(mchSerialNo) && notBlank(privateKeyPath)
                && notBlank(apiV3Key) && notBlank(notifyUrl) && verifyKeyConfigured();
    }

    /** 回调验签材料是否齐一：平台证书，或「公钥 + 公钥 ID」 */
    public boolean verifyKeyConfigured() {
        return notBlank(platformCertPath) || publicKeyConfigured();
    }

    /** 是否使用微信支付公钥模式（新商户默认给公钥） */
    public boolean publicKeyConfigured() {
        return notBlank(publicKeyPath) && notBlank(publicKeyId);
    }

    /** 退款回调地址：显式配置优先，否则由支付回调地址推导；两者都没有就返回 null（不传 notify_url） */
    public String refundNotifyUrl() {
        if (notBlank(refundNotifyUrl)) {
            return refundNotifyUrl;
        }
        if (!notBlank(notifyUrl)) {
            return null;
        }
        // 支付回调约定为 .../api/pay/notify，退款回调放在同层 /api/pay/refund-notify
        int index = notifyUrl.lastIndexOf("/notify");
        return index > 0 ? notifyUrl.substring(0, index) + "/refund-notify" : null;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
