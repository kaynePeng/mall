package com.mall.dto.marketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "秒杀列表：serverTime 用于前端倒计时，禁止用本地时间")
@Data
public class SeckillListVO {

    @Schema(description = "服务端当前时间")
    private LocalDateTime serverTime;

    @Schema(description = "秒杀商品")
    private List<SeckillVO> list;
}
