package com.mall.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Schema(description = "新增/修改收货地址入参")
@Data
public class AddressReq {

    @Schema(description = "地址 id，修改时传")
    private Long id;

    @Schema(description = "收货人", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "收货人不能为空")
    private String name;

    @Schema(description = "联系电话", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "联系电话不能为空")
    private String phone;

    @Schema(description = "省", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "省不能为空")
    private String province;

    @Schema(description = "市", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "市不能为空")
    private String city;

    @Schema(description = "区/县", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "区/县不能为空")
    private String district;

    @Schema(description = "详细地址", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "详细地址不能为空")
    private String detail;

    @Schema(description = "是否默认地址")
    private Boolean isDefault;
}
