package com.mall.dto.storage;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "上传返回")
public class UploadVO {

    @Schema(description = "可直接落库的访问地址")
    private String url;

    @Schema(description = "对象存储内的路径")
    private String objectKey;
}



