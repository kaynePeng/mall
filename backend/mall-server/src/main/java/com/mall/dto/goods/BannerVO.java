package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "首页轮播")
@Data
public class BannerVO {

    @Schema(description = "轮播 id")
    private String id;

    @Schema(description = "图片地址")
    private String image;

    @Schema(description = "跳转的商品 id")
    private String link;
}
