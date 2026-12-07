package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/** 设置生日：只用于付费会员生日礼，保存后可随时改 */
@Schema(description = "设置生日")
@Data
public class BirthdayReq {

    @Schema(description = "生日 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择生日")
    private LocalDate birthday;
}