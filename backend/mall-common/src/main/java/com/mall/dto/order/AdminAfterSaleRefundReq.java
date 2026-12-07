package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "后台退款请求")
public class AdminAfterSaleRefundReq {

    @Schema(description = "备注，会写入售后单审核备注")
    private String remark;

    @Schema(description = "是否线下已退款仅做登记：true 登记 / false（默认）原路退回微信")
    private Boolean offline;
}