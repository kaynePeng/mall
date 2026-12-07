package com.mall.service.auth.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.SmsProperties;
import com.mall.service.auth.SmsCodeStore;
import com.mall.service.auth.SmsService;
import com.mall.sms.AliyunSmsClient;
import com.mall.sms.TencentSmsClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 口径：没配置就报错、dev 固定码不调服务商、真实通道失败要归还额度且不落码。
 * 存取与限频细节在 SmsCodeStoreTest。
 */
@ExtendWith(MockitoExtension.class)
class SmsServiceImplTest {

    private static final String PHONE = "13800000000";

    @Mock
    private SmsCodeStore codeStore;
    @Mock
    private AliyunSmsClient aliyunSmsClient;
    @Mock
    private TencentSmsClient tencentSmsClient;

    /** 没配通道也没开固定码时发送直接失败，不假装成功 */
    @Test
    void withoutChannelAndFixedCodeSendFails() {
        SmsServiceImpl service = service(props(false, ""));

        assertThatThrownBy(() -> service.send(PHONE))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_NOT_CONFIGURED.getCode());
        verify(codeStore, never()).put(anyString(), anyString());
        verify(codeStore, never()).checkRateLimit(anyString());
    }

    /** 通道开着但凭证缺失仍然报错 */
    @Test
    void enabledButMissingCredentialsStillFails() {
        SmsProperties props = props(true, "");
        props.getAliyun().setAccessKeyId("ak");
        // 少了 secret / 签名 / 模板，仍视为未配置
        SmsServiceImpl service = service(props);

        assertThatThrownBy(() -> service.send(PHONE))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_NOT_CONFIGURED.getCode());
        verify(aliyunSmsClient, never()).sendCode(anyString(), anyString());
    }

    /** 开发固定码能通过校验并写进存储 */
    @Test
    void devFixedCodeIsAcceptedAndStored() {
        SmsServiceImpl service = service(props(false, "123456"));
        when(codeStore.expireSeconds()).thenReturn(300);

        SmsService.SendResult result = service.send(PHONE);

        assertThat(result.devCode()).isEqualTo("123456");
        assertThat(result.expireSeconds()).isEqualTo(300);
        verify(codeStore).checkRateLimit(PHONE);
        verify(codeStore).put(PHONE, "123456");
        verify(aliyunSmsClient, never()).sendCode(anyString(), anyString());
        service.verify(PHONE, "123456");
    }

    /** 真实通道发送成功，且验证码不会出现在日志或响应里 */
    @Test
    void realChannelSendsAndDoesNotLeakCode() {
        SmsServiceImpl service = service(aliyunProps());
        when(codeStore.expireSeconds()).thenReturn(300);

        SmsService.SendResult result = service.send(PHONE);

        assertThat(result.devCode()).isNull();
        verify(aliyunSmsClient).sendCode(eq(PHONE), anyString());
        verify(codeStore).put(eq(PHONE), anyString());
    }

    /** 通道发送失败要释放配额且不保存验证码 */
    @Test
    void providerFailureReleasesQuotaAndDoesNotStoreCode() {
        SmsServiceImpl service = service(aliyunProps());
        doThrow(new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信发送失败，请稍后重试"))
                .when(aliyunSmsClient).sendCode(anyString(), anyString());

        assertThatThrownBy(() -> service.send(PHONE))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_SEND_FAILED.getCode());
        verify(codeStore).release(PHONE);
        verify(codeStore, never()).put(anyString(), anyString());
    }

    /** 选腾讯通道时只调腾讯，不碰阿里 */
    @Test
    void tencentProviderSendsThroughTencentOnly() {
        SmsProperties props = tencentProps();
        SmsServiceImpl service = service(props);
        when(codeStore.expireSeconds()).thenReturn(300);

        service.send(PHONE);

        verify(tencentSmsClient).sendCode(eq(PHONE), anyString());
        verify(aliyunSmsClient, never()).sendCode(anyString(), anyString());
    }

    /** 腾讯通道缺自己的凭证时报错 */
    @Test
    void tencentProviderWithoutItsOwnCredentialsFails() {
        // 阿里云配了也没用，provider 选了腾讯就只认腾讯这组
        SmsProperties props = aliyunProps();
        props.setProvider("tencent");
        SmsServiceImpl service = service(props);

        assertThatThrownBy(() -> service.send(PHONE))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_NOT_CONFIGURED.getCode());
        verify(tencentSmsClient, never()).sendCode(anyString(), anyString());
    }

    /** 格式不对的验证码直接拒绝 */
    @Test
    void wrongFormatCodeIsRejected() {
        SmsServiceImpl service = service(props(false, "123456"));

        assertThatThrownBy(() -> service.verify(PHONE, "abc"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_CODE_INVALID.getCode());
    }

    private SmsServiceImpl service(SmsProperties props) {
        return new SmsServiceImpl(codeStore, props, aliyunSmsClient, tencentSmsClient);
    }

    private static SmsProperties props(boolean enabled, String devFixedCode) {
        SmsProperties props = new SmsProperties();
        props.setEnabled(enabled);
        props.setDevFixedCode(devFixedCode);
        return props;
    }

    private static SmsProperties aliyunProps() {
        SmsProperties props = props(true, "");
        props.getAliyun().setAccessKeyId("ak");
        props.getAliyun().setAccessKeySecret("sk");
        props.getAliyun().setSignName("康康集市");
        props.getAliyun().setTemplateCode("SMS_000000");
        return props;
    }

    private static SmsProperties tencentProps() {
        SmsProperties props = props(true, "");
        props.setProvider("tencent");
        props.getTencent().setSecretId("sid");
        props.getTencent().setSecretKey("skey");
        props.getTencent().setSdkAppId("1400000000");
        props.getTencent().setSignName("康康集市");
        props.getTencent().setTemplateId("1234567");
        return props;
    }
}