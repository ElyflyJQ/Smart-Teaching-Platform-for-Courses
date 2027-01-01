package com.courseplatform.module.assignment.controller;

import com.courseplatform.common.api.ApiResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 无数据库的 shell profile 仍支持原有启动探测。 */
@RestController
@Profile("shell")
public class AssignmentShellController {
    @GetMapping("/api/assignments/_shell")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    public ApiResponse<Void> shell() {
        return ApiResponse.notImplemented("作业管理");
    }
}
