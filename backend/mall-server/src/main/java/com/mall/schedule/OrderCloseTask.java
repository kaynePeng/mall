package com.mall.schedule;

import lombok.RequiredArgsConstructor;
import com.mall.service.order.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 未支付订单超时关闭：每分钟扫一次，归还库存并释放优惠券。
 * 多实例靠 Redis 锁保证同一轮只有一个节点执行；锁 TTL 略短于扫描间隔，
 * 节点异常退出后下一轮自然接管。
 */
@Component
@RequiredArgsConstructor
public class OrderCloseTask {

    private static final Logger log = LoggerFactory.getLogger(OrderCloseTask.class);

    private final OrderService orderService;
    private final ScheduleLock scheduleLock;

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void closeTimeoutOrders() {
        scheduleLock.runLocked("order-close", Duration.ofSeconds(55), () -> {
            int count = orderService.closeTimeoutOrders();
            if (count > 0) {
                log.info("超时关闭未支付订单 {} 笔", count);
            }
        });
    }
}