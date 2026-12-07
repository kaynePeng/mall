package com.mall.mapper.order;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.order.OrderItem;
import org.apache.ibatis.annotations.Param;

/**
 * 订单行。按行退款累计的 SQL 在 resources/mapper/order/OrderItemMapper.xml。
 */
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /** 累计行已退金额，一条 UPDATE 加一列，避免两笔按行售后同时结算时互相覆盖 */
    int addRefundedAmount(@Param("id") Long id, @Param("amount") int amount);
}