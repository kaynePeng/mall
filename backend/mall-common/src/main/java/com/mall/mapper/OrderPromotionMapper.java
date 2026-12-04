package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.OrderPromotion;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface OrderPromotionMapper extends BaseMapper<OrderPromotion> {

    /**
     * 用户在某个秒杀活动上已占用的数量：未关闭订单都算占用，关单后自动释放。
     */
    @Select("SELECT COALESCE(SUM(oi.quantity), 0) FROM order_promotions op "
            + "JOIN orders o ON o.id = op.order_id AND o.deleted = 0 "
            + "JOIN order_items oi ON oi.order_id = o.id AND oi.deleted = 0 "
            + "WHERE op.seckill_id = #{seckillId} AND op.deleted = 0 "
            + "AND o.user_id = #{userId} AND o.status <> 'closed'")
    int countUserSeckill(@Param("userId") Long userId, @Param("seckillId") Long seckillId);
}
