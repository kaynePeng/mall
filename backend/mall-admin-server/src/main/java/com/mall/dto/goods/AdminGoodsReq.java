package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "后台商品新增/编辑入参")
public class AdminGoodsReq {

    @Schema(description = "商品 id，新增不传")
    private Long id;

    @Schema(description = "分类 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择分类")
    private Long categoryId;

    @Schema(description = "商品名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写商品名称")
    private String name;

    @Schema(description = "卖点副标题")
    private String subtitle;

    @Schema(description = "封面图地址", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请上传封面图")
    private String cover;

    @Schema(description = "主视频地址，可空")
    private String videoUrl;

    @Schema(description = "展示价（分）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请填写展示价")
    @Min(value = 0, message = "价格不能为负")
    private Integer price;

    @Schema(description = "划线价（分），可空")
    private Integer originPrice;

    @Schema(description = "标签，英文逗号分隔")
    private String tags;

    @Schema(description = "详情富文本")
    private String detail;

    @Schema(description = "排序号，越小越靠前")
    private Integer sort;

    @Schema(description = "状态：1 上架 0 下架")
    private Integer status;

    @Schema(description = "图集地址，按顺序即展示顺序")
    private List<String> images;

    @Valid
    @Schema(description = "规格列表")
    private List<AdminSkuReq> skus;
}



