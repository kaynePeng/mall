package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Schema(description = "商品详情")
@Data
@EqualsAndHashCode(callSuper = true)
public class GoodsDetailVO extends GoodsVO {

    @Schema(description = "图集")
    private List<String> images;

    @Schema(description = "主视频地址，空表示无视频")
    private String videoUrl;

    @Schema(description = "详情文案")
    private String desc;

    @Schema(description = "规格列表")
    private List<SkuVO> skus;
}
