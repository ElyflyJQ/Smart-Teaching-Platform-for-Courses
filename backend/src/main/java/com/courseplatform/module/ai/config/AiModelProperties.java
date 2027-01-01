package com.courseplatform.module.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 只在服务端绑定环境变量；不把配置信息写入业务响应或日志。 */
@ConfigurationProperties("app.ai")
public record AiModelProperties(
        String baseUrl, String apiKey, String model,
        int connectTimeoutMs, int readTimeoutMs, int maxTokens, int historyLimit) {

    public AiModelProperties {
        connectTimeoutMs = connectTimeoutMs > 0 ? connectTimeoutMs : 3_000;
        readTimeoutMs = readTimeoutMs > 0 ? readTimeoutMs : 10_000;
        maxTokens = maxTokens > 0 ? maxTokens : 800;
        historyLimit = historyLimit > 0 ? historyLimit : 6;
    }

    @Override
    public String toString() {
        return "AiModelProperties[redacted]";
    }
}
