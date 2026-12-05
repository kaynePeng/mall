package com.mall.dto.goods;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "后台回复评价入参")
@Data
public class AdminReviewReplyReq {

    @Schema(description = "商家回复", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写回复内容")
    @Size(max = 500, message = "回复最多 500 字")
    private String reply;
}
