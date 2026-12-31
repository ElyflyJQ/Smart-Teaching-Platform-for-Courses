package com.courseplatform.module.ai.controller;

import com.courseplatform.common.api.ApiResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** shell 配置不连接数据库或模型，仅保留模块探测。 */
@RestController
@Profile("shell")
public class AiShellController {
    @GetMapping("/api/ai/_shell")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    public ApiResponse<Void> shell() {
        return ApiResponse.notImplemented("课程 AI 助教");
    }
}
