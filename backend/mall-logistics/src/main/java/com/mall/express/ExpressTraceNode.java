package com.mall.express;

import java.time.LocalDateTime;

/**
 * 第三方返回的单个轨迹节点，已归一化成订单域能直接落库的形态。
 */
public record ExpressTraceNode(String state, String context, LocalDateTime traceTime) {
}