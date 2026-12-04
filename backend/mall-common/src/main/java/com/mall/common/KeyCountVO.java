package com.mall.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "看板名次项：k=名称，v=次数")
@Data
public class KeyCountVO {

    private String k;
    private Long v;
}
