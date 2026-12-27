package com.courseplatform.module.user.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.module.user.dto.LoginRequest;
import com.courseplatform.module.user.dto.LoginResponse;
import com.courseplatform.module.user.dto.TeacherRegisterRequest;
import com.courseplatform.module.user.dto.UserProfileResponse;
import com.courseplatform.module.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录与教师注册接口（成员 A）。
 *
 * <p>作用：这两个接口是 SecurityConfig 明确放行的公共入口；密码校验、BCrypt 与 JWT 签发均委派给
 * UserService，不在 Controller 中写业务逻辑。</p>
 */
@Tag(name = "认证（A）", description = "教师注册、教师/学生/管理员登录")
@RestController
@RequestMapping("/api/auth")
@Profile("!shell")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "教师自助注册", description = "只创建 TEACHER 角色；学生账号只能由教师导入名单批量建立")
    @PostMapping("/register/teacher")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserProfileResponse> registerTeacher(@Valid @RequestBody TeacherRegisterRequest request) {
        return ApiResponse.success(userService.registerTeacher(request));
    }

    @Operation(summary = "用户登录", description = "校验用户名、BCrypt 密码和账号状态，返回 JWT 与用户安全资料")
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(userService.login(request));
    }
}
