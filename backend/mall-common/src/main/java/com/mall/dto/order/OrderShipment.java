package com.mall.dto.order;

/**
 * 物流模块的入参载体：订单域把发货信息交给物流域，物流域不再回查 orders 表。
 * <p>
 * 这是模块边界契约——mall-logistics 只认这个对象，不认识 Order 实体与 OrderMapper。
 * 将来物流抽成独立服务时，只需把「本地调用」换成「HTTP 调用 + 同一份 JSON」，业务逻辑不动。
 *
 * @param orderId    订单 id
 * @param orderNo    订单号，落轨迹表时一并向用户展示
 * @param company    物流公司中文名（如「中通快递」），可能为空
 * @param trackingNo 物流单号，为空表示尚未发货
 */
public record OrderShipment(Long orderId, String orderNo, String company, String trackingNo) {

    /** 是否已发货：有单号才算，只有公司名不算 */
    public boolean shipped() {
        return trackingNo != null && !trackingNo.isBlank();
    }
}