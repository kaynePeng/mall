package com.mall.mapper.goods;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.goods.GoodsSku;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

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

    /**
     * 批量归还库存：key 为 skuId、value 为归还数量，一条 UPDATE 走完，免去按行发 SQL。
     * 数量由调用方先按 skuId 合并，同一 SKU 出现两次要合并成一个 value，否则 CASE 只会命中第一个。
     */
    int restoreStockBatch(@Param("qtyById") Map<Long, Integer> qtyById);
}