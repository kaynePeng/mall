package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "后台评价")
@Data
public class AdminReviewVO {

    @Schema(description = "评价 id")
    private Long id;
    @Schema(description = "商品 id")
    private Long goodsId;
    @Schema(description = "商品名称")
    private String goodsName;
    @Schema(description = "用户昵称")
    private String nickname;
    @Schema(description = "评分 1-5 星")
    private Integer rating;
    @Schema(description = "评价内容")
    private String content;
    @Schema(description = "凭证图地址列表")
    private List<String> images;
    @Schema(description = "是否匿名评价")
    private Boolean anonymous;
    @Schema(description = "商家回复")
    private String reply;
    @Schema(description = "状态：1 显示 0 隐藏")
    private Integer status;
    @Schema(description = "评价时间")
    private LocalDateTime createdAt;
}
