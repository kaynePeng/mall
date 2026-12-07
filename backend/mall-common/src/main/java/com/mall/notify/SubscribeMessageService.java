package com.mall.notify;

import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;

import java.util.List;

/**
 * 业务事件 → 订阅消息。调用方只管触发，内部异步发送、失败只记日志；
 * 未配置模板或未开启时全部跳过，不影响下单、发货、退款主流程。
 */
public interface SubscribeMessageService {

    /** 支付成功通知 */
    void orderPaid(Order order);

    /** 发货通知（含物流公司与单号） */
    void orderShipped(Order order);

    /** 退款完成通知 */
    void orderRefunded(AfterSale afterSale, Order order);

    /** 前端 wx.requestSubscribeMessage 需要的模板 ID，未配置时为空列表 */
    List<String> templateIds();
}