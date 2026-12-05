package com.mall.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.user.Favorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 商品收藏。幂等写入 SQL 在 resources/mapper/user/FavoriteMapper.xml。
 */
@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {

    /** 收藏幂等：已存在或曾被逻辑删除时恢复为未删除，避免唯一键冲突 */
    int revive(@Param("userId") Long userId, @Param("goodsId") Long goodsId);
}