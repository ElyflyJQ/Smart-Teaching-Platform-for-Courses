package com.courseplatform.module.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 只在服务端绑定环境变量；不把配置信息写入业务响应或日志。 */
@ConfigurationProperties("app.ai")
public record AiModelProperties(String baseUrl, String apiKey, String model) {
    @Override
    public String toString() {
        return "AiModelProperties[redacted]";
    }
}
