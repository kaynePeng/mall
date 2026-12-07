package com.mall.mapper.order;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.order.Order;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 订单。退款累计与关单的 SQL 在 resources/mapper/order/OrderMapper.xml。
 */
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * 累计已退金额：退到商品实付（应付减运费）即跳到整单应付，运费随最后一次退款一起退。
     * 只累加一列，不整行写回，避免把并发期间的支付、发货状态覆盖掉。
     */
    int addRefundedAmount(@Param("id") Long id, @Param("amount") int amount);

    /**
     * 累计运营减免：实退小于应退的部分（扣磨损、不退运费）记在这里，
     * 让"钱退了多少"和"这单处理完了吗"分开记，账面不虚增已退金额。
     */
    int addWaivedAmount(@Param("id") Long id, @Param("amount") int amount);

    /**
     * 结清即关单：已退 + 减免 >= 应付。条件写在 SQL 里，重复调用无副作用。
     * 关闭时间由调用方传入，避开库的服务器时区。
     */
    int closeWhenFullyRefunded(@Param("id") Long id, @Param("closeTime") LocalDateTime closeTime);
}