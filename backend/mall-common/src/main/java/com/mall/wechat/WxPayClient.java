package com.mall.wechat;

import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.WxProperties;
import com.mall.dto.order.PayVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 微信支付 API v3 客户端：请求签名、JSAPI/H5 下单、退款、回调验签与解密。
 * 私钥与验签材料都从配置路径读取；缺任何一项都不发请求，直接报 PAY_NOT_CONFIGURED。
 * 验签支持两种模式：平台证书（老商户）与微信支付公钥（新商户），由配置决定用哪个。
 */
@Component
@RequiredArgsConstructor
public class WxPayClient {

    private static final Logger log = LoggerFactory.getLogger(WxPayClient.class);
    private static final String HOST = "https://api.mch.weixin.qq.com";

    private final WxProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private PrivateKey privateKey;
    private PublicKey verifierKey;


    /** 小程序 JSAPI 下单，返回可直接给 uni.requestPayment 的参数 */
    public PayVO jsapi(String orderNo, String description, int totalFen, String openid, String clientIp) {
        requireConfigured();
        Map<String, Object> body = Map.of(
                "appid", props.getAppId(),
                "mchid", props.getMchId(),
                "description", description,
                "out_trade_no", orderNo,
                "notify_url", props.getNotifyUrl(),
                "amount", Map.of("total", totalFen, "currency", "CNY"),
                "payer", Map.of("openid", openid));
        Map<?, ?> resp = post("/v3/pay/transactions/jsapi", body);
        String prepayId = String.valueOf(resp.get("prepay_id"));
        if (prepayId == null || "null".equals(prepayId)) {
            throw new BusinessException(ErrorCode.PAY_CREATE_FAILED, "微信下单未返回 prepay_id");
        }

        String timeStamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonceStr = randomNonce();
        String pkg = "prepay_id=" + prepayId;
        String message = props.getAppId() + "\n" + timeStamp + "\n" + nonceStr + "\n" + pkg + "\n";

        PayVO vo = new PayVO();
        vo.setTimeStamp(timeStamp);
        vo.setNonceStr(nonceStr);
        vo.setPackageValue(pkg);
        vo.setSignType("RSA");
        vo.setPaySign(rsaSign(message));
        return vo;
    }

    /** 微信内 H5 下单，返回 mweb_url（需商户号单独开通 H5 支付） */
    public PayVO h5(String orderNo, String description, int totalFen, String clientIp) {
        requireConfigured();
        Map<String, Object> body = Map.of(
                "appid", props.getH5AppId(),
                "mchid", props.getMchId(),
                "description", description,
                "out_trade_no", orderNo,
                "notify_url", props.getNotifyUrl(),
                "amount", Map.of("total", totalFen, "currency", "CNY"),
                "scene_info", Map.of(
                        "payer_client_ip", clientIp == null ? "127.0.0.1" : clientIp,
                        "h5_info", Map.of("type", "Wap", "wap_url", props.getH5ReturnUrl(),
                                "wap_name", "商城")));
        Map<?, ?> resp = post("/v3/pay/transactions/h5", body);
        String h5Url = resp.get("h5_url") == null ? null : String.valueOf(resp.get("h5_url"));
        if (h5Url == null) {
            throw new BusinessException(ErrorCode.PAY_CREATE_FAILED, "H5 下单未返回 h5_url（需开通 H5 支付）");
        }
        PayVO vo = new PayVO();
        vo.setMwebUrl(h5Url);
        return vo;
    }

    /**
     * 申请退款（原路退回）。金额单位分，outRefundNo 由我们生成、必须全局唯一，
     * 同一笔重复提交时微信按 out_refund_no 幂等返回原结果。
     */
    public RefundResult refund(String outTradeNo, String outRefundNo, String reason,
                               int refundFen, int totalFen) {
        requireConfigured();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("out_trade_no", outTradeNo);
        body.put("out_refund_no", outRefundNo);
        if (reason != null && !reason.isBlank()) {
            body.put("reason", reason.length() > 80 ? reason.substring(0, 80) : reason);
        }
        String notifyUrl = props.refundNotifyUrl();
        if (notifyUrl != null) {
            body.put("notify_url", notifyUrl);
        }
        body.put("amount", Map.of("refund", refundFen, "total", totalFen, "currency", "CNY"));
        Map<?, ?> resp = call("POST", "/v3/refund/domestic/refunds", body, ErrorCode.REFUND_FAILED);
        return new RefundResult(text(resp.get("refund_id")), text(resp.get("status")));
    }

    /** 查询退款单状态：退款回调没到或不确定时用它兜底 */
    public RefundResult queryRefund(String outRefundNo) {
        requireConfigured();
        Map<?, ?> resp = call("GET", "/v3/refund/domestic/refunds/" + outRefundNo, null, ErrorCode.REFUND_FAILED);
        return new RefundResult(text(resp.get("refund_id")), text(resp.get("status")));
    }

    /** 退款结果：status 取 SUCCESS / PROCESSING / ABNORMAL / CLOSED */
    public record RefundResult(String refundId, String status) {

        public boolean success() {
            return "SUCCESS".equals(status);
        }

        public boolean processing() {
            return "PROCESSING".equals(status);
        }
    }

    /**
     * 回调报文验签 + 解密，返回 resource 解密后的明文 JSON。
     * 验签材料缺一不可，且不能跳过验签就改订单状态；公钥模式下还要对上报文头里的公钥 ID。
     */
    public Map<?, ?> parseNotify(String body, String signature, String timestamp, String nonce, String serial) {
        requireConfigured();
        if (props.publicKeyConfigured() && !props.getPublicKeyId().equals(serial)) {
            log.error("回调公钥 ID 不匹配 期望={} 实际={}", props.getPublicKeyId(), serial);
            throw new BusinessException(ErrorCode.PAY_SIGN_ERROR, "回调公钥 ID 不匹配");
        }
        String message = timestamp + "\n" + nonce + "\n" + body + "\n";
        if (!rsaVerify(message, signature)) {
            throw new BusinessException(ErrorCode.PAY_SIGN_ERROR);
        }
        Map<?, ?> envelope;
        try {
            envelope = objectMapper.readValue(body, Map.class);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.PAY_SIGN_ERROR, "回调报文格式错误");
        }
        Map<?, ?> resource = (Map<?, ?>) envelope.get("resource");
        if (resource == null) {
            throw new BusinessException(ErrorCode.PAY_SIGN_ERROR, "回调缺少 resource");
        }
        String plain = decrypt(
                String.valueOf(resource.get("ciphertext")),
                String.valueOf(resource.get("nonce")),
                resource.get("associated_data") == null ? "" : String.valueOf(resource.get("associated_data")));
        try {
            return objectMapper.readValue(plain, Map.class);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.PAY_SIGN_ERROR, "解密报文格式错误");
        }
    }

    /* ---------------- 内部实现 ---------------- */

    private Map<?, ?> post(String path, Map<String, Object> body) {
        return call("POST", path, body, ErrorCode.PAY_CREATE_FAILED);
    }

    /**
     * 统一发请求：API v3 的 Authorization 签名与出错处理都在这里。
     * 非 2xx 时把微信返回的 code / message 带进异常，方便后台看清是参数问题还是资质问题。
     */
    private Map<?, ?> call(String method, String path, Map<String, Object> body, ErrorCode errorCode) {
        String json = "";
        if (body != null) {
            try {
                json = objectMapper.writeValueAsString(body);
            } catch (IOException e) {
                throw new BusinessException(errorCode, "请求体序列化失败");
            }
        }
        String nonce = randomNonce();
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String signature = rsaSign(method + "\n" + path + "\n" + timestamp + "\n" + nonce + "\n" + json + "\n");
        String auth = "WECHATPAY2-SHA256-RSA2048 mchid=\"" + props.getMchId() + "\","
                + "nonce_str=\"" + nonce + "\","
                + "signature=\"" + signature + "\","
                + "timestamp=\"" + timestamp + "\","
                + "serial_no=\"" + props.getMchSerialNo() + "\"";

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(HOST + path))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("Authorization", auth)
                .timeout(Duration.ofSeconds(15));
        builder = "GET".equals(method)
                ? builder.GET()
                : builder.POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        try {
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                log.error("微信支付接口失败 method={} path={} status={} body={}", method, path,
                        response.statusCode(), response.body());
                throw new BusinessException(errorCode, wechatMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readValue(response.body(), Map.class);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用微信支付接口异常 path={}", path, e);
            throw new BusinessException(errorCode, "调用微信支付接口异常");
        }
    }

    /** 把微信错误报文转成一句人话：{"code":"PARAM_ERROR","message":"..."} */
    private String wechatMessage(int status, String body) {
        try {
            Map<?, ?> error = objectMapper.readValue(body, Map.class);
            String code = text(error.get("code"));
            String message = text(error.get("message"));
            if (code != null || message != null) {
                return "微信返回 " + status + "：" + (message == null ? code : message)
                        + (code == null ? "" : "（" + code + "）");
            }
        } catch (IOException ignored) {
            // 报文不是 JSON，退回通用文案
        }
        return "微信接口返回 " + status;
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String rsaSign(String message) {
        try {
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(loadPrivateKey());
            signer.update(message.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signer.sign());
        } catch (Exception e) {
            log.error("微信支付签名失败", e);
            throw new BusinessException(ErrorCode.PAY_CREATE_FAILED, "签名失败，请检查商户私钥");
        }
    }

    private boolean rsaVerify(String message, String signature) {
        try {
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(loadVerifierKey());
            verifier.update(message.getBytes(StandardCharsets.UTF_8));
            return verifier.verify(Base64.getDecoder().decode(signature));
        } catch (Exception e) {
            log.error("微信支付回调验签异常", e);
            return false;
        }
    }

    private String decrypt(String ciphertext, String nonce, String associatedData) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            SecretKeySpec key = new SecretKeySpec(props.getApiV3Key().getBytes(StandardCharsets.UTF_8), "AES");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, nonce.getBytes(StandardCharsets.UTF_8)));
            if (!associatedData.isEmpty()) {
                cipher.updateAAD(associatedData.getBytes(StandardCharsets.UTF_8));
            }
            return new String(cipher.doFinal(Base64.getDecoder().decode(ciphertext)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("微信支付回调解密失败", e);
            throw new BusinessException(ErrorCode.PAY_SIGN_ERROR, "回调解密失败");
        }
    }

    private PrivateKey loadPrivateKey() throws Exception {
        if (privateKey == null) {
            String pem = Files.readString(Path.of(props.getPrivateKeyPath()), StandardCharsets.UTF_8)
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");
            privateKey = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
        }
        return privateKey;
    }

    /**
     * 回调验签用的公钥：配了公钥文件就用公钥模式（文件可以是公钥 PEM，也可以是 X.509 证书），
     * 否则读平台证书。读一次缓存住，换证书需要重启（证书轮换按运维手册执行）。
     */
    private PublicKey loadVerifierKey() throws Exception {
        if (verifierKey == null) {
            if (props.publicKeyConfigured()) {
                String pem = Files.readString(Path.of(props.getPublicKeyPath()), StandardCharsets.UTF_8);
                verifierKey = pem.contains("BEGIN CERTIFICATE")
                        ? certPublicKey(pem)
                        : KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(
                                pem.replace("-----BEGIN PUBLIC KEY-----", "")
                                        .replace("-----END PUBLIC KEY-----", "")
                                        .replaceAll("\\s", ""))));
            } else {
                try (var in = Files.newInputStream(Path.of(props.getPlatformCertPath()))) {
                    verifierKey = ((X509Certificate) CertificateFactory.getInstance("X.509")
                            .generateCertificate(in)).getPublicKey();
                }
            }
        }
        return verifierKey;
    }

    private static PublicKey certPublicKey(String pem) throws Exception {
        try (var in = new java.io.ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8))) {
            return ((X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in)).getPublicKey();
        }
    }

    private String randomNonce() {
        byte[] bytes = new byte[12];
        new SecureRandom().nextBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8).replaceAll("[^A-Za-z0-9]", "0");
    }

    private void requireConfigured() {
        if (!props.payConfigured()) {
            throw new BusinessException(ErrorCode.PAY_NOT_CONFIGURED);
        }
    }
}
