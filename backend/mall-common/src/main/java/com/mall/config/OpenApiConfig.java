package com.mall.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mallOpenApi() {
        return new OpenAPI().info(new Info()
                .title("商城后端 API")
                .version("1.0.0")
                .description("微信小程序 + H5 共用接口。金额单位统一为「分」。"));
    }
}


