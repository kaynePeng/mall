package com.mall.mapper.goods;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.goods.Goods;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

public interface GoodsMapper extends BaseMapper<Goods> {

    /**
     * 批量增减销量：key 为 goodsId、value 为增减量（负数即扣减），SQL 在 resources/mapper/goods/GoodsMapper.xml。
     * 下限 0 由 SQL 的 GREATEST 保证；数量由调用方先按 goodsId 合并。
     */
    int adjustSalesBatch(@Param("deltaById") Map<Long, Integer> deltaById);
}