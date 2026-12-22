package com.courseplatform.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档配置。
 *
 * <p>作用：统一 Swagger UI 展示的平台标题、版本和说明。访问地址：
 * http://localhost:8081/swagger-ui/index.html。</p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI coursePlatformOpenApi() {
        return new OpenAPI().info(new Info()
                .title("课程智慧教学平台 API")
                .version("v0.1.0-scaffold")
                .description("四人小组模块化单体后端外壳。当前仅有公共探测接口，业务接口待各 module 实现。"));
    }
}

