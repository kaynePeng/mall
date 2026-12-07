package com.mall.sms;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.SmsProperties;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 用本地假服务代替腾讯云：验证 TC3 签名头齐全、请求体字段与 +86 前缀，以及返回码翻译。
 */
class TencentSmsClientTest {

    private HttpServer server;
    private final AtomicReference<Headers> lastHeaders = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private volatile String responseBody =
            "{\"Response\":{\"SendStatusSet\":[{\"Code\":\"Ok\",\"Message\":\"send success\"}],\"RequestId\":\"r\"}}";

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            lastHeaders.set(exchange.getRequestHeaders());
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    /** 按腾讯云 TC3 规范签名并发送成功 */
    @Test
    void buildsTc3SignedRequestAndSucceeds() throws Exception {
        TencentSmsClient client = client();

        client.sendCode("13800000000", "654321");

        Headers headers = lastHeaders.get();
        assertThat(headers.getFirst("X-TC-Action")).isEqualTo("SendSms");
        assertThat(headers.getFirst("X-TC-Version")).isEqualTo("2021-01-11");
        assertThat(headers.getFirst("X-TC-Region")).isEqualTo("ap-guangzhou");
        assertThat(headers.getFirst("Authorization"))
                .startsWith("TC3-HMAC-SHA256 Credential=sid/")
                .contains("/sms/tc3_request, SignedHeaders=content-type;host, Signature=");

        @SuppressWarnings("unchecked")
        Map<String, Object> body = new ObjectMapper().readValue(lastBody.get(), Map.class);
        assertThat(body.get("PhoneNumberSet")).isEqualTo(java.util.List.of("+8613800000000"));
        assertThat(body.get("TemplateParamSet")).isEqualTo(java.util.List.of("654321"));
        assertThat(body.get("SmsSdkAppId")).isEqualTo("1400000000");
        assertThat(body.get("SignName")).isEqualTo("康康集市");
        assertThat(body.get("TemplateId")).isEqualTo("1234567");
    }

    /** 发送状态码翻成可读错误 */
    @Test
    void translatesSendStatusToReadableMessage() {
        responseBody = "{\"Response\":{\"SendStatusSet\":[{\"Code\":\"LimitExceeded.PhoneNumberDailyLimit\","
                + "\"Message\":\"too many\"}],\"RequestId\":\"r\"}}";
        TencentSmsClient client = client();

        assertThatThrownBy(() -> client.sendCode("13800000000", "654321"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("频繁")
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_SEND_FAILED.getCode());
    }

    /** ResponseError 里的鉴权错误翻成可读提示 */
    @Test
    void translatesAuthErrorFromResponseError() {
        responseBody = "{\"Response\":{\"Error\":{\"Code\":\"AuthFailure.SecretIdNotFound\","
                + "\"Message\":\"secret id not exist\"},\"RequestId\":\"r\"}}";
        TencentSmsClient client = client();

        assertThatThrownBy(() -> client.sendCode("13800000000", "654321"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("AccessKey");
    }

    private TencentSmsClient client() {
        SmsProperties props = new SmsProperties();
        props.setEnabled(true);
        props.setProvider("tencent");
        props.getTencent().setSecretId("sid");
        props.getTencent().setSecretKey("skey");
        props.getTencent().setSdkAppId("1400000000");
        props.getTencent().setSignName("康康集市");
        props.getTencent().setTemplateId("1234567");
        props.getTencent().setEndpoint("http://127.0.0.1:" + server.getAddress().getPort());
        return new TencentSmsClient(props, new ObjectMapper());
    }
}