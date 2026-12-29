package com.courseplatform.module.user.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.module.user.api.TeacherOption;
import com.courseplatform.module.user.dto.ChangePasswordRequest;
import com.courseplatform.module.user.dto.UpdateProfileRequest;
import com.courseplatform.module.user.dto.UserProfileResponse;
import com.courseplatform.module.user.service.UserService;
import com.courseplatform.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 当前用户资料与教师选项接口（成员 A）。
 *
 * <p>作用：/api/users/me** 对任意已登录角色开放且只能操作自己；
 * 教师选项仅 TEACHER / ADMIN 可读，用于创建班级时选择班主任。</p>
 */
@Tag(name = "用户与个人信息（A）", description = "个人资料、修改密码、班主任教师选项")
@RestController
@RequestMapping("/api/users")
@Profile("!shell")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "查询当前登录用户")
    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(userService.getProfile(loginUser.userId()));
    }

    @Operation(summary = "修改本人资料", description = "仅允许修改姓名、邮箱、手机号")
    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> updateMe(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ApiResponse.success(userService.updateProfile(loginUser.userId(), request));
    }

    @Operation(summary = "修改本人密码", description = "校验原密码，新密码 BCrypt 保存；修改成功后前端需重新登录")
    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userService.changePassword(loginUser.userId(), request);
        return ApiResponse.success(null);
    }

    @Operation(summary = "启用中的教师列表", description = "用于创建班级时选择班主任，仅教师/管理员可访问")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @GetMapping("/teachers")
    public ApiResponse<List<TeacherOption>> teachers() {
        return ApiResponse.success(userService.listTeachers());
    }
}
