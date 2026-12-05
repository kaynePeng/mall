package com.mall.mapper.goods;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.GoodsSku;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface GoodsSkuMapper extends BaseMapper<GoodsSku> {

    /**
     * 扣减库存：stock >= qty 才更新，返回 0 表示库存不足，由调用方抛业务异常回滚事务。
     */
    @Update("UPDATE goods_skus SET stock = stock - #{qty}, update_time = NOW() "
            + "WHERE id = #{id} AND deleted = 0 AND stock >= #{qty}")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    /** 取消订单归还库存 */
    @Update("UPDATE goods_skus SET stock = stock + #{qty}, update_time = NOW() "
            + "WHERE id = #{id} AND deleted = 0")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}

