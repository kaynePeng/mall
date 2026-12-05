package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "提交商品评价入参")
@Data
public class ReviewSubmitReq {

    @Schema(description = "订单 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "订单不能为空")
    private Long orderId;

    @Schema(description = "订单行 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "订单行不能为空")
    private Long orderItemId;

    @Schema(description = "评分 1-5 星", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择评分")
    @Min(value = 1, message = "评分最低 1 星")
    @Max(value = 5, message = "评分最高 5 星")
    private Integer rating;

    @Schema(description = "评价内容", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写评价内容")
    @Size(max = 500, message = "评价内容最多 500 字")
    private String content;

    @Schema(description = "凭证图地址，逗号分隔，最多 6 张")
    @Size(max = 1000, message = "凭证图地址过长")
    private String images;

    @Schema(description = "是否匿名评价，默认否")
    private Boolean anonymous;
}
