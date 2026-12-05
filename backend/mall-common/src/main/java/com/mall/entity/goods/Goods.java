package com.mall.entity.goods;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品（对应 goods）。price / originPrice 单位为分。
 */
@Data
@TableName("goods")
public class Goods {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "所属分类 id")
    private Long categoryId;
    @Schema(description = "商品名称")
    private String name;
    @Schema(description = "卖点副标题")
    private String subtitle;
    @Schema(description = "封面图地址")
    private String cover;
    /** 主视频地址，为空表示无视频。ALWAYS 是为了后台「移除视频」时能把库里的值写成 NULL（默认策略会跳过 null 字段） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "主视频地址，为空表示无视频")
    private String videoUrl;
    @Schema(description = "展示价（分）")
    private Integer price;
    @Schema(description = "划线价（分）")
    private Integer originPrice;
    @Schema(description = "已售数量")
    private Integer sales;
    @Schema(description = "标签，英文逗号分隔")
    private String tags;
    @Schema(description = "详情富文本")
    private String detail;
    @Schema(description = "排序号，越小越靠前")
    private Integer sort;
    @Schema(description = "状态：1 上架 0 下架")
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

