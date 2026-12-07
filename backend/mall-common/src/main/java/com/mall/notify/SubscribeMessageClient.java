package com.mall.notify;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * 小程序订阅消息客户端：access_token 进程内缓存（提前 5 分钟刷新），
 * 发送失败只记日志不抛，保证主流程（支付回调、发货、退款）不受影响。
 * 错误码口径：43101 用户未订阅、40003 openid 无效属正常情况，INFO；其余 WARN 并带 errmsg。
 */
@Configuration
@EnableConfigurationProperties(SubscribeProperties.class)
@RequiredArgsConstructor
public class SubscribeMessageClient {

    private static final Logger log = LoggerFactory.getLogger(SubscribeMessageClient.class);
    private static final String TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/token"
            + "?grant_type=client_credential&appid={appid}&secret={secret}";
    private static final String SEND_URL = "https://api.weixin.qq.com/cgi-bin/message/subscribe/send"
            + "?access_token={token}";

    private final SubscribeProperties props;
    private final RestClient restClient = RestClient.create();

    private volatile String accessToken;
    private volatile long tokenExpireAt;

    /** 发送一条订阅消息；调用方保证 openid / templateId / data 已就绪 */
    public void send(String openid, String templateId, String page, Map<String, String> data) {
        if (!props.accessConfigured()) {
            return;
        }
        Map<String, Object> formatted = new HashMap<>();
        data.forEach((key, value) -> formatted.put(key, Map.of("value", value)));
        Map<String, Object> body = new HashMap<>();
        body.put("touser", openid);
        body.put("template_id", templateId);
        body.put("page", page);
        body.put("miniprogram_state", props.getState());
        body.put("lang", "zh_CN");
        body.put("data", formatted);

        // token 过期（40001/42001）时微信只会拒收一次，清缓存重试一次即可，不必做循环
        Map<?, ?> resp = post(token(), body);
        int errcode = errcode(resp);
        if (errcode == 40001 || errcode == 42001) {
            clearToken();
            resp = post(token(), body);
            errcode = errcode(resp);
        }
        if (errcode == 0) {
            return;
        }
        if (errcode == 43101 || errcode == 40003) {
            log.info("订阅消息未送达 openid={} template={} errcode={} errmsg={}", openid, templateId,
                    errcode, resp == null ? null : resp.get("errmsg"));
            return;
        }
        log.warn("订阅消息发送失败 openid={} template={} errcode={} errmsg={}", openid, templateId,
                errcode, resp == null ? null : resp.get("errmsg"));
    }

    private Map<?, ?> post(String token, Map<String, Object> body) {
        try {
            return restClient.post()
                    .uri(SEND_URL, token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
        } catch (RuntimeException e) {
            log.warn("订阅消息请求异常：{}", e.getMessage());
            return null;
        }
    }

    private synchronized String token() {
        if (accessToken != null && Instant.now().getEpochSecond() < tokenExpireAt) {
            return accessToken;
        }
        Map<?, ?> resp = restClient.get()
                .uri(TOKEN_URL, props.getMpAppId(), props.getMpAppSecret())
                .retrieve()
                .body(Map.class);
        String token = resp == null ? null : str(resp.get("access_token"));
        if (token == null) {
            throw new IllegalStateException("获取小程序 access_token 失败："
                    + (resp == null ? "空响应" : resp.get("errmsg")));
        }
        int expiresIn = resp.get("expires_in") == null ? 7200 : Integer.parseInt(str(resp.get("expires_in")));
        // 提前 5 分钟刷新，避免边界上刚拿到就过期
        tokenExpireAt = Instant.now().getEpochSecond() + Math.max(60, expiresIn - 300);
        accessToken = token;
        return token;
    }

    private synchronized void clearToken() {
        accessToken = null;
        tokenExpireAt = 0;
    }

    private static int errcode(Map<?, ?> resp) {
        if (resp == null || resp.get("errcode") == null) {
            return -1;
        }
        return Integer.parseInt(str(resp.get("errcode")));
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}