package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "后台发券入参")
@Data
public class AdminCouponIssueReq {

    @Schema(description = "指定用户 id；为空表示发给全部正常用户")
    private Long userId;
}
