package com.mall.express;

import com.mall.dto.order.OrderShipment;
import com.mall.dto.order.OrderTraceListVO;

/**
 * 订单物流轨迹：按需回源 + 落库缓存。签收后不再回源，避免白花配额。
 * <p>
 * 边界约定：本模块不认识订单实体，只接收调用方给过来的 {@link OrderShipment}。
 * 订单归属校验、订单是否存在由订单域负责——这样将来把本模块抽成独立服务时，
 * 只需要把本地调用换成 HTTP 调用，这里的方法签名和逻辑都不用改。
 */
public interface OrderTraceService {

    /** C 端查询：按需回源；未配置查询服务时返回已缓存轨迹并标记 supported=false */
    OrderTraceListVO list(OrderShipment shipment);

    /** 管理端查看：只读缓存，不触发第三方 */
    OrderTraceListVO cached(OrderShipment shipment);

    /** 管理端手动刷新：强制回源一次；未配置查询服务时抛 EXPRESS_NOT_CONFIGURED */
    OrderTraceListVO refresh(OrderShipment shipment);
}