package com.courseplatform;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 骨架冒烟测试。
 *
 * <p>作用：验证 shell profile 不依赖 MySQL 也能加载完整 Spring 上下文，
 * 公共探测接口正常返回，并且任一业务模块占位接口明确返回 501。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("shell")
class PlatformApplicationTests {

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void contextLoadsWithoutDatabase() {
        // 能运行到这里即说明公共层、安全配置和全部模块外壳可加载。
    }

    @Test
    void systemPingReturnsUp() throws Exception {
        HttpResponse<String> response = get("/api/system/ping");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"code\":0"));
        assertTrue(response.body().contains("\"status\":\"UP\""));
    }

    @Test
    void businessShellReturnsNotImplemented() throws Exception {
        HttpResponse<String> response = get("/api/assignments/_shell");
        assertEquals(501, response.statusCode());
        assertTrue(response.body().contains("\"code\":50100"));
    }
}
