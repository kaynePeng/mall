package com.mall.entity.order;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单明细（对应 order_items）。字段均为下单时快照，不回查商品表。
 */
@Data
@TableName("order_items")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "所属订单 id")
    private Long orderId;
    @Schema(description = "商品 id")
    private Long goodsId;
    @Schema(description = "规格 id")
    private Long skuId;
    @Schema(description = "下单时的商品名称快照")
    private String goodsName;
    @Schema(description = "下单时的规格快照")
    private String skuSpec;
    @Schema(description = "下单时的封面快照")
    private String cover;
    @Schema(description = "成交单价（分）")
    private Integer price;
    @Schema(description = "数量")
    private Integer quantity;
    @Schema(description = "本行分摊后的实付金额（分），券与积分优惠按行均摊")
    private Integer payAmount;
    @Schema(description = "本行已退款金额（分）")
    private Integer refundedAmount;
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
