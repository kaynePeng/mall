package com.mall.sms;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.SmsProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 用本地假服务代替阿里云：验证签名字段齐全、参数编码正确，以及返回码怎么翻译成异常。
 */
class AliyunSmsClientTest {

    private HttpServer server;
    private final AtomicReference<String> lastQuery = new AtomicReference<>();
    private volatile String responseBody = "{\"Code\":\"OK\",\"Message\":\"OK\"}";

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            lastQuery.set(exchange.getRequestURI().getRawQuery());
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

    /** 按阿里云规范拼签名请求并能发送成功 */
    @Test
    void buildsSignedRequestAndSucceeds() {
        AliyunSmsClient client = client();

        client.sendCode("13800000000", "654321");

        String query = lastQuery.get();
        assertThat(query).contains("Action=SendSms")
                .contains("PhoneNumbers=13800000000")
                .contains("SignName=%E5%BA%B7%E5%BA%B7%E9%9B%86%E5%B8%82")
                .contains("Signature=")
                // TemplateParam 里的 {"code":"654321"} 必须整体百分号编码
                .contains("TemplateParam=%7B%22code%22%3A%22654321%22%7D");
    }

    /** 把服务商的错误码翻成人能看懂的话 */
    @Test
    void translatesProviderErrorToReadableMessage() {
        responseBody = "{\"Code\":\"isv.BUSINESS_LIMIT_CONTROL\",\"Message\":\"触发分钟级流控\"}";
        AliyunSmsClient client = client();

        assertThatThrownBy(() -> client.sendCode("13800000000", "654321"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("频繁")
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.SMS_SEND_FAILED.getCode());
    }

    private AliyunSmsClient client() {
        SmsProperties props = new SmsProperties();
        props.setEnabled(true);
        props.getAliyun().setAccessKeyId("ak");
        props.getAliyun().setAccessKeySecret("sk");
        props.getAliyun().setSignName("康康集市");
        props.getAliyun().setTemplateCode("SMS_000000");
        props.getAliyun().setEndpoint("http://127.0.0.1:" + server.getAddress().getPort());
        return new AliyunSmsClient(props, new ObjectMapper());
    }
}