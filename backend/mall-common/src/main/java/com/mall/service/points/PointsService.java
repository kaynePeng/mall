package com.mall.service.points;

/**
 * 积分账户：100 积分抵 1 元（1 积分 = 1 分），支付成功按实付 1 元赠 1 积分。
 */
public interface PointsService {

    int balance(Long userId);

    /** 下单抵扣，余额不足抛业务异常；返回实际抵扣积分数 */
    int deduct(Long userId, int points, Long orderId, String remark);

    /** 支付成功赠送积分 */
    void earn(Long userId, int points, Long orderId, String remark);

    /** 关单退回抵扣积分 */
    void refund(Long userId, int points, Long orderId, String remark);

    /** 该单支付时赠送的积分合计（按 earn 流水汇总） */
    int earned(Long userId, Long orderId);

    /** 扣回指定积分：余额不足时扣到 0 为止，返回实际扣回的积分 */
    int revoke(Long userId, int points, Long orderId, String remark);
}
