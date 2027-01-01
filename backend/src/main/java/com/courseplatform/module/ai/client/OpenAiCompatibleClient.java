package com.courseplatform.module.ai.client;

import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.ai.config.AiModelProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.List;
import java.util.Map;

/** OpenAI 兼容的同步接口，不跟随重定向，不记录正文和密钥。 */
@Component
@Profile("!shell")
@EnableConfigurationProperties(AiModelProperties.class)
public class OpenAiCompatibleClient implements LlmClient {
    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleClient.class);
    private static final String COMPLETIONS = "/chat/completions";
    private static final int MAX_RESPONSE_BYTES = 256 * 1024;
    private static final int MAX_REPLY_LENGTH = 8_000;
    private static final int MAX_ATTEMPTS = 2;
    private final AiModelProperties config;
    private final ObjectMapper json;
    private final RestClient http;

    public OpenAiCompatibleClient(AiModelProperties config, ObjectMapper json) {
        this.config = config;
        this.json = json;
        var requests = new SimpleClientHttpRequestFactory() {
            @Override
            protected void prepareConnection(HttpURLConnection connection, String method) throws IOException {
                super.prepareConnection(connection, method);
                connection.setInstanceFollowRedirects(false);
            }
        };
        requests.setConnectTimeout(config.connectTimeoutMs());
        requests.setReadTimeout(config.readTimeoutMs());
        http = RestClient.builder().requestFactory(requests).build();
    }

    @Override
    public String complete(List<Message> messages) {
        if (blank(config.baseUrl()) || blank(config.apiKey()) || blank(config.model())) {
            throw new BusinessException(ErrorCode.AI_UNAVAILABLE, "AI 助教尚未配置模型，请联系管理员");
        }
        URI endpoint = endpoint(config.baseUrl());
        RestClientException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return http.post().uri(endpoint)
                        .headers(headers -> headers.setBearerAuth(config.apiKey().strip()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("model", config.model().strip(), "messages", messages,
                                "stream", false, "max_tokens", config.maxTokens()))
                        .exchange((request, response) -> {
                            if (!response.getStatusCode().is2xxSuccessful()) {
                                log.warn("AI 模型调用被上游拒绝，HTTP {}", response.getStatusCode().value());
                                throw unavailable();
                            }
                            byte[] body = response.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
                            if (body.length == 0 || body.length > MAX_RESPONSE_BYTES) {
                                throw unavailable();
                            }
                            var tree = json.readTree(body);
                            if (tree == null) throw unavailable();
                            var result = tree.path("choices").path(0).path("message").path("content");
                            if (!result.isTextual() || result.textValue().isBlank()
                                    || result.textValue().length() > MAX_REPLY_LENGTH) {
                                throw unavailable();
                            }
                            return result.textValue().strip();
                        });
            } catch (RestClientException ex) {
                last = ex;
                log.warn("AI 模型请求失败（第 {} 次）：连接、超时或响应格式异常", attempt);
            }
        }
        log.warn("AI 模型请求在 {} 次尝试后仍失败", MAX_ATTEMPTS);
        throw unavailable();
    }

    private static URI endpoint(String baseUrl) {
        try {
            var base = URI.create(baseUrl.strip());
            if (base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null
                    || base.getFragment() != null
                    || !("http".equalsIgnoreCase(base.getScheme()) || "https".equalsIgnoreCase(base.getScheme()))) {
                throw new IllegalArgumentException();
            }
            String url = base.toString().replaceAll("/+$", "");
            return URI.create(url.endsWith(COMPLETIONS) ? url : url + COMPLETIONS);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.AI_UNAVAILABLE, "AI 助教模型地址配置无效，请联系管理员");
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static BusinessException unavailable() {
        return new BusinessException(ErrorCode.AI_UNAVAILABLE);
    }
}
