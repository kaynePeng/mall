package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "后台商品详情（编辑态）")
public class AdminGoodsDetailVO {

    @Schema(description = "商品 id")
    private Long id;

    @Schema(description = "分类 id")
    private Long categoryId;

    @Schema(description = "商品名称")
    private String name;

    @Schema(description = "卖点副标题")
    private String subtitle;

    @Schema(description = "封面图")
    private String cover;

    @Schema(description = "主视频地址")
    private String videoUrl;

    @Schema(description = "展示价（分）")
    private Integer price;

    @Schema(description = "划线价（分）")
    private Integer originPrice;

    @Schema(description = "标签，英文逗号分隔")
    private String tags;

    @Schema(description = "详情富文本")
    private String detail;

    @Schema(description = "排序号")
    private Integer sort;

    @Schema(description = "状态：1 上架 0 下架")
    private Integer status;

    @Schema(description = "图集地址")
    private List<String> images;

    @Schema(description = "规格列表")
    private List<AdminSkuReq> skus;
}



