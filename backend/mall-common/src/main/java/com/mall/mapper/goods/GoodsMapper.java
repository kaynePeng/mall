package com.mall.mapper.goods;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.goods.Goods;
import org.apache.ibatis.annotations.Param;

public interface GoodsMapper extends BaseMapper<Goods> {

    /** 销量增减：delta 为正加、为负减，SQL 在 resources/mapper/goods/GoodsMapper.xml，下限 0 由 SQL 保证 */
    int adjustSales(@Param("id") Long id, @Param("delta") int delta);
}