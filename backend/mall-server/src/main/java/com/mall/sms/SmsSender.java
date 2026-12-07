package com.mall.sms;

/**
 * 短信通道：一个服务商一个实现，由 app.sms.provider 选择用哪一个。
 * 实现里只管发，失败抛 BusinessException(SMS_SEND_FAILED)，配置缺失由 SmsServiceImpl 提前拦。
 */
public interface SmsSender {

    void sendCode(String phone, String code);
}