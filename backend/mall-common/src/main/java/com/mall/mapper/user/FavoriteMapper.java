package com.mall.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.Favorite;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {

    /** 收藏幂等：已存在或曾被逻辑删除时恢复为未删除，避免唯一键冲突 */
    @Insert("INSERT INTO favorites (user_id, goods_id, deleted, create_time, update_time) "
            + "VALUES (#{userId}, #{goodsId}, 0, NOW(), NOW()) "
            + "ON DUPLICATE KEY UPDATE deleted = 0, update_time = NOW()")
    int revive(@Param("userId") Long userId, @Param("goodsId") Long goodsId);
}
