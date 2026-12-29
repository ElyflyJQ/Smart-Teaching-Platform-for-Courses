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
                .version("v0.2.0-A")
                .description("四人小组模块化单体后端。A 线已实现 JWT 用户认证、个人中心、班级与学生管理；B/C/D 仍为占位。"));
    }
}
