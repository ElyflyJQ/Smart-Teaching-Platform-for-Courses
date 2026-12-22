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
 * 用户与认证控制器外壳（成员 A 负责）。
 *
 * <p>作用：预留 /api/users REST 入口及接口文档分组。后续在这里定义真实接口，
 * 参数用 DTO + Jakarta Validation，返回统一 ApiResponse/PageResponse。</p>
 *
 * <p>当前只有 /_shell 占位端点，调用返回 HTTP 501，说明业务尚未实现；
 * 请勿把占位响应当作可用功能，也不要绕过 service 直接操作 Mapper。</p>
 */
@Tag(name = "用户与认证（外壳）", description = "成员 A 负责：教师/学生登录、教师注册、个人信息、修改密码及批量建立学生账号")
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Operation(summary = "模块外壳占位", description = "返回 501，表示此模块的业务接口尚未实现")
    @GetMapping("/_shell")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    public ApiResponse<Void> shell() {
        return ApiResponse.notImplemented("用户与认证");
    }
}
