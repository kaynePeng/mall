package com.mall.mapper.marketing;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.SeckillActivity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface SeckillActivityMapper extends BaseMapper<SeckillActivity> {

    /**
     * 扣活动库存并累计已抢：时间/状态/库存都在同一条 UPDATE 里复核，防止先查后改被并发穿透。
     * 时间用 Java 传入，不用 DB 的 NOW()，避免 MySQL 容器 UTC 与业务东八区错位。
     */
    @Update("UPDATE seckill_activities SET stock = stock - #{qty}, sold = sold + #{qty}, update_time = NOW() "
            + "WHERE id = #{id} AND deleted = 0 AND status = 1 AND stock >= #{qty} "
            + "AND start_time <= #{now} AND end_time >= #{now}")
    int deductStock(@Param("id") Long id, @Param("qty") int qty, @Param("now") LocalDateTime now);

    /** 关单回补活动库存与已抢数量 */
    @Update("UPDATE seckill_activities SET stock = stock + #{qty}, sold = GREATEST(sold - #{qty}, 0), "
            + "update_time = NOW() WHERE id = #{id} AND deleted = 0")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}
