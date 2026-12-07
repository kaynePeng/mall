package com.mall.mapper.order;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.order.AfterSale;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 售后单。状态流转全部走带当前状态条件的 UPDATE：并发双击时只有一个请求能改成功，
 * 另一个拿 0 行自己退出，避免同一笔钱被结算两次（整行 updateById 做不到这点）。
 */
@Mapper
public interface AfterSaleMapper extends BaseMapper<AfterSale> {

    /**
     * 退款成功结算：approved / returned / refunding → refunded。
     * 返回 0 表示状态已被别的请求改过（重复回调、并发点击），调用方必须直接退出。
     */
    int settle(@Param("id") Long id, @Param("refundId") String refundId,
               @Param("remark") String remark, @Param("refundTime") LocalDateTime refundTime);

    /** 发起微信退款前抢占：approved / returned → refunding，返回 0 表示不能再提交 */
    int markRefunding(@Param("id") Long id, @Param("refundNo") String refundNo, @Param("remark") String remark,
                      @Param("actualAmount") Integer actualAmount);

    /** 线下登记时记实退金额：只有还没结算的单才写得进去 */
    int saveActualAmount(@Param("id") Long id, @Param("actualAmount") int actualAmount);

    /** 微信退款失败回退：只有 refunding 才回退，返回 0 表示已不是退款中，忽略 */
    int revertRefunding(@Param("id") Long id, @Param("status") String status, @Param("remark") String remark);

    /** 微信受理中时只补退款单号，不动状态 */
    int saveRefundId(@Param("id") Long id, @Param("refundId") String refundId);
}