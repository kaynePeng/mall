package com.mall.dto.order;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "预支付结果：小程序用 JSAPI 字段，H5 用 mwebUrl")
@Data
public class PayVO {

    @Schema(description = "时间戳（秒）")
    private String timeStamp;

    @Schema(description = "随机串")
    private String nonceStr;

    @Schema(description = "预支付交易会话标识，格式 prepay_id=xxx")
    @JsonProperty("package")
    private String packageValue;

    @Schema(description = "签名类型")
    private String signType;

    @Schema(description = "签名")
    private String paySign;

    @Schema(description = "H5 支付跳转地址")
    private String mwebUrl;
}
