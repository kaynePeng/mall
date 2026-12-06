package com.mall.express.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.enums.TraceState;
import com.mall.express.ExpressProperties;
import com.mall.express.ExpressProvider;
import com.mall.express.ExpressQueryResult;
import com.mall.express.ExpressTraceNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * 快递鸟即时查询（RequestType=1002）实现。
 * 签名规则：DataSign = Base64(MD5(RequestData + AppKey))，DataType=2 表示 JSON。
 */
@Component
public class KdniaoExpressProvider implements ExpressProvider {

    private static final Logger log = LoggerFactory.getLogger(KdniaoExpressProvider.class);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ExpressProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public KdniaoExpressProvider(ExpressProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 超时必须短：用户在订单详情等，第三方慢不能把页面拖死
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public boolean configured() {
        return properties.configured();
    }

    @Override
    public ExpressQueryResult query(String companyCode, String trackingNo) {
        if (!configured()) {
            return ExpressQueryResult.empty();
        }
        try {
            String requestData = objectMapper.writeValueAsString(
                    Map.of("ShipperCode", companyCode, "LogisticCode", trackingNo));
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("RequestData", requestData);
            form.add("EBusinessID", properties.getEBusinessId());
            form.add("RequestType", "1002");
            form.add("DataSign", dataSign(requestData));
            form.add("DataType", "2");

            String body = restClient.post()
                    .uri(properties.getEndpoint())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
            return parse(body, trackingNo);
        } catch (Exception e) {
            // 第三方异常/超时一律降级：上层只拿到空结果，用户仍能看到单号
            log.warn("快递鸟查询失败 trackingNo={} {}", trackingNo, e.toString());
            return ExpressQueryResult.empty();
        }
    }

    private ExpressQueryResult parse(String body, String trackingNo) throws Exception {
        if (body == null || body.isBlank()) {
            return ExpressQueryResult.empty();
        }
        JsonNode root = objectMapper.readTree(body);
        if (!root.path("Success").asBoolean(false)) {
            String reason = root.path("Reason").asText("");
            log.warn("快递鸟返回失败 trackingNo={} reason={}", trackingNo, reason);
            // 免费版只覆盖 4 家快递，其余公司会一直失败。别让用户以为是"还没更新"
            return unsupported(reason)
                    ? ExpressQueryResult.rejected("该物流公司暂不支持轨迹查询，可复制单号自行查询")
                    : ExpressQueryResult.empty();
        }
        JsonNode traces = root.path("Traces");
        if (!traces.isArray() || traces.isEmpty()) {
            return ExpressQueryResult.empty();
        }
        String rootState = root.path("State").asText("");
        List<ExpressTraceNode> nodes = new ArrayList<>();
        int size = traces.size();
        for (int i = 0; i < size; i++) {
            JsonNode node = traces.get(i);
            LocalDateTime time = parseTime(node.path("AcceptTime").asText(""));
            String context = node.path("AcceptStation").asText("").trim();
            if (time == null || context.isEmpty()) {
                continue;
            }
            nodes.add(new ExpressTraceNode(stateOf(i, size, rootState), context, time));
        }
        return ExpressQueryResult.ok(nodes);
    }

    /** 快递鸟对"不在套餐内"的快递返回 1002/1004 之类的失败码，Reason 里带"不支持" */
    private boolean unsupported(String reason) {
        return reason != null && (reason.contains("不支持") || reason.contains("无法查询"));
    }

    /**
     * 快递鸟即时查询只在根节点给一个 State，节点本身不带状态。
     * shortcut: 最新节点用根 State、最老节点记为已揽收、中间记为运输中；
     * 换成订阅推送接口（逐节点带状态）后可去掉这个推断。
     */
    private String stateOf(int index, int size, String rootState) {
        if (index == 0) {
            TraceState state = TraceState.fromKdniao(rootState);
            return (state == null ? TraceState.TRANSIT : state).getCode();
        }
        return index == size - 1 ? TraceState.COLLECTED.getCode() : TraceState.TRANSIT.getCode();
    }

    private LocalDateTime parseTime(String raw) {
        if (raw == null || raw.length() < 19) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.substring(0, 19), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private String dataSign(String requestData) {
        try {
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            byte[] digest = md5.digest((requestData + properties.getAppKey()).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 不可用", e);
        }
    }
}