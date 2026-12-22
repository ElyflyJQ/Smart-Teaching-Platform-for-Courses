package com.courseplatform.module.user.controller;

import com.courseplatform.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录/注册接口外壳（成员 A 负责）。
 *
 * <p>作用：预留 /api/auth/** 入口，后续在此实现教师/学生登录与教师注册。
 * JWT 签发、密码校验与账号状态校验放在 service；禁止把密码或令牌明文写入日志。</p>
 *
 * <p>当前只有 /_shell 占位端点，没有可用的认证功能。</p>
 */
@Tag(name = "登录与注册（外壳）", description = "成员 A 负责：教师/学生登录、教师注册")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Operation(summary = "模块外壳占位", description = "返回 501，表示登录与注册尚未实现")
    @GetMapping("/_shell")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    public ApiResponse<Void> shell() {
        return ApiResponse.notImplemented("登录与注册");
    }
}
