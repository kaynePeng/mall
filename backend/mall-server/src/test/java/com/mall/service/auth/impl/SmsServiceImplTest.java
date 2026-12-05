package com.mall.service.auth.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.service.auth.SmsCodeStore;
import com.mall.service.auth.SmsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 只覆盖「没通道就报错、dev 固定码直接通过」这两条口径，存取逻辑在 SmsCodeStoreTest。
 */
@ExtendWith(MockitoExtension.class)
class SmsServiceImplTest {

    private static final String PHONE = "13800000000";

    @Mock
    private SmsCodeStore codeStore;

    @Test
    void withoutChannelAndFixedCodeSendFails() {
        SmsServiceImpl service = new SmsServiceImpl(codeStore, false, "");

        assertThatThrownBy(() -> service.send(PHONE))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_NOT_CONFIGURED.getCode());
        verify(codeStore, never()).put(anyString(), anyString());
    }

    @Test
    void enabledWithoutRealChannelStillFails() {
        SmsServiceImpl service = new SmsServiceImpl(codeStore, true, "");

        assertThatThrownBy(() -> service.send(PHONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("尚未接入");
    }

    @Test
    void devFixedCodeIsAcceptedAndStored() {
        SmsServiceImpl service = new SmsServiceImpl(codeStore, false, "123456");
        when(codeStore.expireSeconds()).thenReturn(300);

        SmsService.SendResult result = service.send(PHONE);

        assertThat(result.devCode()).isEqualTo("123456");
        assertThat(result.expireSeconds()).isEqualTo(300);
        verify(codeStore).checkRateLimit(PHONE);
        verify(codeStore).put(PHONE, "123456");
        service.verify(PHONE, "123456");
    }

    @Test
    void wrongFormatCodeIsRejected() {
        SmsServiceImpl service = new SmsServiceImpl(codeStore, false, "123456");

        assertThatThrownBy(() -> service.verify(PHONE, "abc"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_CODE_INVALID.getCode());
    }
}