package com.mall.entity.marketing;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 秒杀活动（对应 seckill_activities）。seckillPrice 单位为分。
 */
@Data
@TableName("seckill_activities")
public class SeckillActivity {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "商品 id")
    private Long goodsId;
    @Schema(description = "规格 id，为空表示不限规格")
    private Long skuId;
    @Schema(description = "秒杀价（分）")
    private Integer seckillPrice;
    @Schema(description = "活动剩余库存")
    private Integer stock;
    @Schema(description = "已抢数量")
    private Integer sold;
    @Schema(description = "每人限购数量")
    private Integer perUserLimit;
    @Schema(description = "活动开始时间")
    private LocalDateTime startTime;
    @Schema(description = "活动结束时间")
    private LocalDateTime endTime;
    @Schema(description = "排序号，越小越靠前")
    private Integer sort;
    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建人")
    private String createdBy;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "修改人")
    private String updatedBy;
    @TableLogic
    @Schema(description = "逻辑删除：0 未删除 1 已删除")
    private Integer deleted;
}
