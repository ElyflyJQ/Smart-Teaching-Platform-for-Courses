package com.courseplatform.module.user.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.user.dto.AdminUserResponse;
import com.courseplatform.module.user.dto.ResetPasswordResponse;
import com.courseplatform.module.user.dto.UpdateProfileRequest;
import com.courseplatform.module.user.dto.UpdateUserStatusRequest;
import com.courseplatform.module.user.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员用户管理接口（成员 A）。
 *
 * <p>整个 Controller 仅 ADMIN 可访问。包含分页列表/搜索/筛选、详情、
 * 编辑基本资料、启用/停用、重置密码；不提供物理删除或角色修改。</p>
 */
@Tag(name = "用户管理（A·管理员）", description = "用户分页检索、资料维护、启用停用、重置密码")
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@Profile("!shell")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @Operation(summary = "用户分页列表", description = "keyword 匹配用户名/姓名/学号；role=ADMIN|TEACHER|STUDENT；status=0|1")
    @GetMapping
    public ApiResponse<PageResponse<AdminUserResponse>> listUsers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status
    ) {
        return ApiResponse.success(adminUserService.listUsers(page, size, keyword, role, status));
    }

    @Operation(summary = "查看用户详情")
    @GetMapping("/{userId}")
    public ApiResponse<AdminUserResponse> getUser(@PathVariable Long userId) {
        return ApiResponse.success(adminUserService.getUser(userId));
    }

    @Operation(summary = "管理员编辑用户基本资料", description = "仅可改姓名、邮箱、手机号；用户名/学号/角色只读")
    @PutMapping("/{userId}")
    public ApiResponse<AdminUserResponse> updateUser(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ApiResponse.success(adminUserService.updateUser(userId, request));
    }

    @Operation(summary = "启用/停用账号", description = "status=1启用，status=0停用；停用后旧 JWT 也立即失效；管理员账号不可停用")
    @PutMapping("/{userId}/status")
    public ApiResponse<AdminUserResponse> updateStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return ApiResponse.success(adminUserService.updateStatus(userId, request));
    }

    @Operation(summary = "重置用户密码", description = "将密码重置为默认密码 123456，服务端仅存 BCrypt 哈希；旧密码立即失效")
    @PostMapping("/{userId}/reset-password")
    public ApiResponse<ResetPasswordResponse> resetPassword(@PathVariable Long userId) {
        return ApiResponse.success(adminUserService.resetPassword(userId));
    }
}
