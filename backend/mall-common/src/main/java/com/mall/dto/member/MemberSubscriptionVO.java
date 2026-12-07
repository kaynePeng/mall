package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/** 后台会员订阅列表行 */
@Schema(description = "会员订阅")
@Data
public class MemberSubscriptionVO {

    @Schema(description = "用户 id")
    private Long userId;
    @Schema(description = "昵称")
    private String nickname;
    @Schema(description = "手机号")
    private String phone;
    @Schema(description = "套餐名称")
    private String planName;
    @Schema(description = "生效时间")
    private LocalDateTime startTime;
    @Schema(description = "到期时间")
    private LocalDateTime endTime;
    @Schema(description = "状态：active 生效 / expired 已过期")
    private String status;
    @Schema(description = "累计实付（分）：该用户所有已支付的会员卡订单")
    private Integer paidAmount;
}