package com.mall.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 我的会员卡：未开通时 active=0，其余字段为空 */
@Schema(description = "我的付费会员卡")
@Data
public class MemberCardVO {

    @Schema(description = "是否生效中：0 否 1 是")
    private Integer active;
    @Schema(description = "套餐 id")
    private Long planId;
    @Schema(description = "套餐名称")
    private String planName;
    @Schema(description = "生效时间")
    private LocalDateTime startTime;
    @Schema(description = "到期时间")
    private LocalDateTime endTime;
    @Schema(description = "剩余天数，未开通为 0")
    private Integer remainDays;
    @Schema(description = "生日，为空时生日礼不发放")
    private LocalDate birthday;
}