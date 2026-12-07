package com.mall.notify.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.user.User;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.notify.SubscribeMessageClient;
import com.mall.notify.SubscribeMessageService;
import com.mall.notify.SubscribeProperties;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 订阅消息发送：查 openid → 组装逻辑字段 → 按配置模板的关键词映射成微信要求的 data。
 * 发送放到单线程队列里，网络抖动不拖慢支付回调与后台操作。
 * shortcut: 队列无持久化，进程重启时未发出的消息会丢；量级上来或要求必达时改消息表 + 定时补偿。
 */
@Service
@RequiredArgsConstructor
public class SubscribeMessageServiceImpl implements SubscribeMessageService {

    private static final Logger log = LoggerFactory.getLogger(SubscribeMessageServiceImpl.class);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 微信限制：thing 20 个以内字符、character_string 32 个以内 */
    private static final int THING_MAX = 20;
    private static final int STRING_MAX = 32;

    private final SubscribeProperties props;
    private final SubscribeMessageClient client;
    private final UserMapper userMapper;
    private final OrderItemMapper orderItemMapper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "subscribe-message");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public void orderPaid(Order order) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("orderNo", order.getOrderNo());
        fields.put("amount", yuan(order.getPayAmount()));
        fields.put("goods", goodsSummary(order.getId()));
        fields.put("time", time(order.getPayTime() == null ? LocalDateTime.now() : order.getPayTime()));
        dispatch("paid", order, fields);
    }

    @Override
    public void orderShipped(Order order) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("orderNo", order.getOrderNo());
        fields.put("company", order.getCompany());
        fields.put("trackingNo", order.getTrackingNo());
        fields.put("time", time(order.getShipTime() == null ? LocalDateTime.now() : order.getShipTime()));
        dispatch("shipped", order, fields);
    }

    @Override
    public void orderRefunded(AfterSale afterSale, Order order) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("orderNo", order.getOrderNo());
        fields.put("amount", yuan(afterSale.getAmount()));
        fields.put("reason", reasonText(afterSale.getReason()));
        fields.put("time", time(afterSale.getRefundTime() == null ? LocalDateTime.now() : afterSale.getRefundTime()));
        dispatch("refund", order, fields);
    }

    @Override
    public List<String> templateIds() {
        return props.templateIds();
    }

    private void dispatch(String scene, Order order, Map<String, String> fields) {
        SubscribeProperties.Template template = props.template(scene);
        if (template == null || !props.accessConfigured() || order == null || order.getUserId() == null) {
            return;
        }
        Long orderId = order.getId();
        Long userId = order.getUserId();
        executor.submit(() -> {
            try {
                User user = userMapper.selectById(userId);
                // 只有小程序用户才有 openid_mp，H5 下单的用户收不到订阅消息
                String openid = user == null ? null : user.getOpenidMp();
                if (openid == null || openid.isBlank()) {
                    return;
                }
                Map<String, String> data = new LinkedHashMap<>();
                template.getKeys().forEach((field, keyword) -> {
                    String value = fit(keyword, fields.get(field));
                    if (value != null && !value.isBlank()) {
                        data.put(keyword, value);
                    }
                });
                if (data.isEmpty()) {
                    return;
                }
                client.send(openid, template.getId(), props.getPage() + "?id=" + orderId, data);
            } catch (RuntimeException e) {
                log.warn("订阅消息发送异常 scene={} orderId={}：{}", scene, orderId, e.getMessage());
            }
        });
    }

    /** 按关键词前缀裁剪长度：thing 20 字、character_string 32 字，其它按 32 兜底 */
    private static String fit(String keyword, String value) {
        if (value == null) {
            return null;
        }
        int max = keyword != null && keyword.startsWith("thing") ? THING_MAX : STRING_MAX;
        return value.length() <= max ? value : value.substring(0, max);
    }

    private String goodsSummary(Long orderId) {
        OrderItem item = orderItemMapper.selectOne(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId).last("limit 1"));
        return item == null ? "订单商品" : item.getGoodsName();
    }

    private static String yuan(Integer fen) {
        return BigDecimal.valueOf(fen == null ? 0 : fen).movePointLeft(2).toPlainString();
    }

    private static String time(LocalDateTime time) {
        return time.format(TIME_FORMAT);
    }

    /** 退款原因编码转文案，与 C 端售后页保持一致 */
    private static String reasonText(String reason) {
        if (reason == null) {
            return "退款";
        }
        return switch (reason) {
            case "quality" -> "商品质量问题";
            case "wrong_item" -> "发错货或少件";
            case "not_as_described" -> "商品与描述不符";
            case "no_reason" -> "不想要了";
            default -> reason;
        };
    }
}