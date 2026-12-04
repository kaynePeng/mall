package com.mall.service.auth;

/**
 * 短信验证码：未配置短信通道时明确报错，不伪造发送成功。
 * 本地联调可用 app.sms.dev-fixed-code 指定固定验证码，生产必须留空。
 */
public interface SmsService {

    /** 发送验证码，返回有效期与本地联调验证码（生产为 null） */
    SendResult send(String phone);

    /** 校验验证码，成功后立即失效 */
    void verify(String phone, String code);

    record SendResult(int expireSeconds, String devCode) {
    }
}
