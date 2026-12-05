package com.mall.mapper.marketing;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.marketing.CouponTemplate;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface CouponTemplateMapper extends BaseMapper<CouponTemplate> {

    /**
     * 领券时锁模板行：查到与插入之间不允许其它领券事务插队，
     * 把「每人限领」和「发行量」两个先查后插的竞态收敛成串行。
     */
    @Select("SELECT * FROM coupon_templates WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    CouponTemplate selectForUpdate(@Param("id") Long id);
}