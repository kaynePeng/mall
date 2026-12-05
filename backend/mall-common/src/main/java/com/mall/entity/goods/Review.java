package com.mall.entity.goods;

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
 * 商品评价（对应 reviews）。一笔订单行只能评价一次，靠 uk_order_item 保证幂等。
 */
@Data
@TableName("reviews")
public class Review {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "评价用户 id")
    private Long userId;
    @Schema(description = "关联订单 id")
    private Long orderId;
    @Schema(description = "关联订单行 id")
    private Long orderItemId;
    @Schema(description = "商品 id")
    private Long goodsId;
    @Schema(description = "评分 1-5 星")
    private Integer rating;
    @Schema(description = "评价内容")
    private String content;
    @Schema(description = "晒图 URL，逗号分隔")
    private String images;
    @Schema(description = "是否匿名：1 是 0 否")
    private Integer isAnonymous;
    @Schema(description = "商家回复")
    private String reply;
    @Schema(description = "状态：1 显示 0 隐藏")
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
