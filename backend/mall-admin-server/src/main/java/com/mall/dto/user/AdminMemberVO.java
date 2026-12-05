package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "后台会员信息")
@Data
public class AdminMemberVO {

    @Schema(description = "用户 id")
    private Long id;
    @Schema(description = "昵称")
    private String nickname;
    @Schema(description = "手机号")
    private String phone;
    @Schema(description = "头像")
    private String avatar;
    @Schema(description = "状态：1 正常 0 停用")
    private Integer status;
    @Schema(description = "注册时间")
    private LocalDateTime createdAt;
    @Schema(description = "会员等级：1 普通 2 银卡 3 金卡 4 钻石")
    private Integer level;
    @Schema(description = "会员等级名称")
    private String levelName;
    @Schema(description = "累计成长值")
    private Integer growthValue;
}
