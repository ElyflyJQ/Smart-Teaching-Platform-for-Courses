package com.courseplatform.common.web;

import com.courseplatform.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 平台公共探测接口。
 *
 * <p>作用：只用于确认骨架已经启动，不代表任何业务模块。正式业务接口由各成员在
 * 自己的 module 目录下实现；数据库连接的完整健康状态可查看 /actuator/health。</p>
 */
@Tag(name = "系统探测（公共外壳）", description = "确认后端骨架是否正常启动")
@RestController
@RequestMapping("/api/system")
public class SystemController {

    @Operation(summary = "骨架运行探测", description = "不访问数据库，仅返回当前应用外壳状态")
    @GetMapping("/ping")
    public ApiResponse<Map<String, String>> ping() {
        return ApiResponse.success(Map.of(
                "status", "UP",
                "service", "course-platform",
                "stage", "scaffold"
        ));
    }
}

