package com.mall.sms;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.SmsProperties;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * 腾讯云短信（SendSms 2021-01-11）：JDK HttpClient + TC3-HMAC-SHA256 签名，不引 SDK。
 * 模板参数按单变量传递，模板需申请为「验证码」类型，变量就是验证码本身。
 */
@Component
@RequiredArgsConstructor
public class TencentSmsClient implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(TencentSmsClient.class);
    private static final String SERVICE = "sms";
    private static final String ACTION = "SendSms";
    private static final String VERSION = "2021-01-11";
    private static final String CONTENT_TYPE = "application/json; charset=utf-8";

    private final SmsProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Override
    public void sendCode(String phone, String code) {
        // 腾讯云要求 E.164 格式，国内号码补 +86
        String phoneNumber = phone.startsWith("+") ? phone : "+86" + phone;
        String payload;
        try {
            payload = objectMapper.writeValueAsString(Map.of(
                    "PhoneNumberSet", List.of(phoneNumber),
                    "SmsSdkAppId", props.getTencent().getSdkAppId(),
                    "SignName", props.getTencent().getSignName(),
                    "TemplateId", props.getTencent().getTemplateId(),
                    "TemplateParamSet", List.of(code)));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信请求体构造失败");
        }

        long timestamp = Instant.now().getEpochSecond();
        String date = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC)
                .format(Instant.ofEpochSecond(timestamp));
        String authorization = "TC3-HMAC-SHA256 Credential=" + props.getTencent().getSecretId() + "/" + date
                + "/" + SERVICE + "/tc3_request, SignedHeaders=content-type;host, Signature="
                + signature(date, timestamp, payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(props.getTencent().getEndpoint()))
                .header("Content-Type", CONTENT_TYPE)
                .header("X-TC-Action", ACTION)
                .header("X-TC-Version", VERSION)
                .header("X-TC-Timestamp", String.valueOf(timestamp))
                .header("X-TC-Region", props.getTencent().getRegion())
                .header("Authorization", authorization)
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
        String body;
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            body = response.body();
        } catch (Exception e) {
            log.error("调用腾讯云短信接口异常 phone={}", mask(phone), e);
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信服务不可用，请稍后重试");
        }
        checkResult(phone, body);
    }

    /** TC3 签名：先签 canonicalRequest，再逐层 HMAC 派生日期/服务/签名密钥 */
    private String signature(String date, long timestamp, String payload) {
        String canonicalRequest = "POST\n/\n\ncontent-type:" + CONTENT_TYPE + "\nhost:" + host()
                + "\n\ncontent-type;host\n" + sha256Hex(payload);
        String stringToSign = "TC3-HMAC-SHA256\n" + timestamp + "\n" + date + "/" + SERVICE + "/tc3_request\n"
                + sha256Hex(canonicalRequest);
        byte[] secretDate = hmac(("TC3" + props.getTencent().getSecretKey()).getBytes(StandardCharsets.UTF_8), date);
        byte[] secretService = hmac(secretDate, SERVICE);
        byte[] secretSigning = hmac(secretService, "tc3_request");
        return HexFormat.of().formatHex(hmac(secretSigning, stringToSign));
    }

    private void checkResult(String phone, String body) {
        Map<?, ?> response;
        try {
            response = (Map<?, ?>) objectMapper.readValue(body, Map.class).get("Response");
        } catch (Exception e) {
            log.error("腾讯云短信返回无法解析 body={}", body);
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信服务返回异常");
        }
        if (response == null) {
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信服务返回异常");
        }
        Map<?, ?> error = (Map<?, ?>) response.get("Error");
        if (error != null) {
            String code = String.valueOf(error.get("Code"));
            String message = String.valueOf(error.get("Message"));
            log.warn("腾讯云短信发送失败 phone={} code={} message={}", mask(phone), code, message);
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, translate(code, message));
        }
        List<?> statuses = (List<?>) response.get("SendStatusSet");
        Map<?, ?> status = statuses == null || statuses.isEmpty() ? null : (Map<?, ?>) statuses.get(0);
        String code = status == null ? null : String.valueOf(status.get("Code"));
        if ("Ok".equals(code)) {
            return;
        }
        String message = status == null ? null : String.valueOf(status.get("Message"));
        log.warn("腾讯云短信未受理 phone={} code={} message={}", mask(phone), code, message);
        throw new BusinessException(ErrorCode.SMS_SEND_FAILED, translate(code, message));
    }

    /** 常见错误转成人话，其余透传腾讯云 message */
    private static String translate(String code, String message) {
        if (code == null) {
            return message == null ? "短信发送失败" : message;
        }
        if (code.startsWith("LimitExceeded")) {
            return "该号码发送过于频繁，请稍后再试";
        }
        return switch (code) {
            case "InvalidParameterValue.IncorrectPhoneNumber" -> "手机号格式不正确";
            case "FailedOperation.SignatureIncorrectOrUnapproved",
                 "FailedOperation.TemplateIncorrectOrUnapproved" -> "短信签名或模板未审核通过";
            case "AuthFailure.SecretIdNotFound", "AuthFailure.SignatureFailure" -> "AccessKey 无效或签名不匹配";
            case "FailedOperation.InsufficientBalanceInSmsPackage" -> "短信套餐包余额不足";
            default -> message == null ? "短信发送失败" : message;
        };
    }

    private String host() {
        return URI.create(props.getTencent().getEndpoint()).getHost();
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信签名计算失败");
        }
    }

    private static byte[] hmac(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信签名计算失败");
        }
    }

    private static String mask(String phone) {
        return phone != null && phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : "***";
    }
}