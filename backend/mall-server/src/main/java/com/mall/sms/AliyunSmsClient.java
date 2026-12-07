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
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * 阿里云短信（dysmsapi RPC 风格）：只用 JDK HttpClient + HMAC-SHA1 拼签名，不引 SDK。
 * 模板变量固定按 ${code} 传，模板需在控制台申请为「验证码」类型。
 */
@Component
@RequiredArgsConstructor
public class AliyunSmsClient implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(AliyunSmsClient.class);
    private static final String API_VERSION = "2017-05-25";

    private final SmsProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /** 发送验证码短信；失败抛 SMS_SEND_FAILED 并带上阿里云返回的原因 */
    @Override
    public void sendCode(String phone, String code) {
        Map<String, String> params = new TreeMap<>();
        params.put("AccessKeyId", props.getAliyun().getAccessKeyId());
        params.put("Action", "SendSms");
        params.put("Format", "JSON");
        params.put("PhoneNumbers", phone);
        params.put("RegionId", props.getAliyun().getRegionId());
        params.put("SignName", props.getAliyun().getSignName());
        params.put("SignatureMethod", "HMAC-SHA1");
        params.put("SignatureNonce", UUID.randomUUID().toString());
        params.put("SignatureVersion", "1.0");
        params.put("TemplateCode", props.getAliyun().getTemplateCode());
        params.put("TemplateParam", "{\"code\":\"" + code + "\"}");
        params.put("Timestamp", ZonedDateTime.now(ZoneOffset.UTC)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")));
        params.put("Version", API_VERSION);

        StringBuilder query = new StringBuilder();
        params.forEach((key, value) -> query.append(percentEncode(key)).append('=')
                .append(percentEncode(value)).append('&'));
        String canonical = query.substring(0, query.length() - 1);
        String signature = sign("GET&%2F&" + percentEncode(canonical));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(props.getAliyun().getEndpoint() + "/?Signature=" + percentEncode(signature) + "&" + canonical))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        String body;
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            body = response.body();
        } catch (Exception e) {
            log.error("调用阿里云短信接口异常 phone={}", mask(phone), e);
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信服务不可用，请稍后重试");
        }
        checkResult(phone, body);
    }

    /** 阿里云成功返回 Code=OK；其它 Code 都是业务失败（限流、模板、签名等） */
    private void checkResult(String phone, String body) {
        String code;
        String message;
        try {
            Map<?, ?> result = objectMapper.readValue(body, Map.class);
            code = result.get("Code") == null ? null : String.valueOf(result.get("Code"));
            message = result.get("Message") == null ? null : String.valueOf(result.get("Message"));
        } catch (Exception e) {
            log.error("阿里云短信返回无法解析 body={}", body);
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信服务返回异常");
        }
        if ("OK".equals(code)) {
            return;
        }
        log.warn("阿里云短信发送失败 phone={} code={} message={}", mask(phone), code, message);
        String hint = switch (code == null ? "" : code) {
            case "isv.BUSINESS_LIMIT_CONTROL" -> "该号码发送过于频繁，请稍后再试";
            case "isv.MOBILE_NUMBER_ILLEGAL" -> "手机号格式不正确";
            case "isv.SMS_SIGNATURE_ILLEGAL", "isv.SMS_TEMPLATE_ILLEGAL" -> "短信签名或模板未审核通过";
            case "isp.RAM_PERMISSION_DENY" -> "AccessKey 没有短信发送权限";
            default -> message == null ? "短信发送失败" : message;
        };
        throw new BusinessException(ErrorCode.SMS_SEND_FAILED, hint);
    }

    /** 阿里云要求的百分号编码：URLEncoder 之后补 RFC3986 的三处差异 */
    private static String percentEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("*", "%2A")
                .replace("%7E", "~");
    }

    private String sign(String stringToSign) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec((props.getAliyun().getAccessKeySecret() + "&").getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            return Base64.getEncoder().encodeToString(mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            log.error("短信签名计算失败", e);
            throw new BusinessException(ErrorCode.SMS_SEND_FAILED, "短信签名计算失败，请检查 AccessKey Secret");
        }
    }

    private static String mask(String phone) {
        return phone != null && phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : "***";
    }
}