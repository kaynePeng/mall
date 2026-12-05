package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "用户资料")
@Data
public class UserVO {

    @Schema(description = "用户 id")
    private String id;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "手机号，未绑定时为空")
    private String phone;
}
