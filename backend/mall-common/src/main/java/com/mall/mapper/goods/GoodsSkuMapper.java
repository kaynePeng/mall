package com.mall.mapper.goods;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.goods.GoodsSku;
import org.apache.ibatis.annotations.Param;

/**
 * 商品 SKU。扣减/归还库存的 SQL 在 resources/mapper/goods/GoodsSkuMapper.xml。
 */
public interface GoodsSkuMapper extends BaseMapper<GoodsSku> {

    /**
     * 扣减库存：stock >= qty 才更新，返回 0 表示库存不足，由调用方抛业务异常回滚事务。
     */
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    /** 取消订单归还库存 */
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}