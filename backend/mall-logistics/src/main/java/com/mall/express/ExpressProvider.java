package com.mall.express;

import java.util.List;

/**
 * 物流轨迹查询适配：不同服务商实现这一层，上层的缓存、配额、落库逻辑不感知第三方。
 */
public interface ExpressProvider {

    /** 凭证是否齐全；false 时上层直接降级，不发起网络请求 */
    boolean configured();

    /**
     * 查询轨迹，按时间倒序返回。查询失败返回空列表，不抛异常——
     * 轨迹查不到不能影响订单详情主流程。
     */
    List<ExpressTraceNode> query(String companyCode, String trackingNo);
}