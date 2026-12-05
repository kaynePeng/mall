package com.mall.mapper.order;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.order.OrderPromotion;
import org.apache.ibatis.annotations.Param;

/**
 * 订单优惠关联。跨表计数 SQL 在 resources/mapper/order/OrderPromotionMapper.xml。
 */
public interface OrderPromotionMapper extends BaseMapper<OrderPromotion> {

    /**
     * 用户在某个秒杀活动上已占用的数量：未关闭订单都算占用，关单后自动释放。
     */
    int countUserSeckill(@Param("userId") Long userId, @Param("seckillId") Long seckillId);
}