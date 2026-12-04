package com.mall.schedule;

import com.mall.service.order.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 未支付订单超时关闭：每分钟扫一次，归还库存并释放优惠券。
 * shortcut: 单实例定时任务，多实例部署时会重复扫描（关闭操作本身幂等，可接受），
 *          水平扩容后改用分布式调度或数据库抢占。
 */
@Component
public class OrderCloseTask {

    private static final Logger log = LoggerFactory.getLogger(OrderCloseTask.class);

    private final OrderService orderService;

    public OrderCloseTask(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void closeTimeoutOrders() {
        int count = orderService.closeTimeoutOrders();
        if (count > 0) {
            log.info("超时关闭未支付订单 {} 笔", count);
        }
    }
}
