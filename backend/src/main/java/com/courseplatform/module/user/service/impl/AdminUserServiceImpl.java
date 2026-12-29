package com.courseplatform.module.user.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.user.dto.AdminUserResponse;
import com.courseplatform.module.user.dto.ResetPasswordResponse;
import com.courseplatform.module.user.dto.UpdateProfileRequest;
import com.courseplatform.module.user.dto.UpdateUserStatusRequest;
import com.courseplatform.module.user.entity.SysUser;
import com.courseplatform.module.user.enums.UserRole;
import com.courseplatform.module.user.mapper.UserMapper;
import com.courseplatform.module.user.service.AdminUserService;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Locale;

/**
 * 管理员用户管理实现（成员 A）。
 *
 * <p>权限门槛在 AdminUserController @PreAuthorize("hasRole('ADMIN')")；
 * 本类负责查询条件、状态约束、BCrypt 重置密码与输出安全字段。</p>
 */
@Service
@Profile("!shell")
public class AdminUserServiceImpl implements AdminUserService {

    /**
     * 管理员重置用户密码时统一的默认密码。
     * 与新建学生账号的初始密码保持一致，便于课程演示；用户登录后应尽快自行修改。
     */
    public static final String DEFAULT_RESET_PASSWORD = "123456";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AdminUserServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> listUsers(
            long page, long size, String keyword, String role, Integer status
    ) {
        PageQuery pageQuery = new PageQuery(page, size);
        String normalizedRole = normalizeRole(role);
        validateStatus(status);
        var query = Wrappers.<SysUser>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            String k = keyword.trim();
            query.and(wrapper -> wrapper
                    .like(SysUser::getUsername, k)
                    .or().like(SysUser::getRealName, k)
                    .or().like(SysUser::getStudentNo, k));
        }
        if (normalizedRole != null) {
            query.eq(SysUser::getRole, normalizedRole);
        }
        if (status != null) {
            query.eq(SysUser::getStatus, status);
        }
        query.orderByDesc(SysUser::getCreatedAt).orderByDesc(SysUser::getId);
        Page<SysUser> result = userMapper.selectPage(new Page<>(pageQuery.page(), pageQuery.size()), query);
        return PageResponse.of(
                result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(),
                pageQuery.page(),
                pageQuery.size()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponse getUser(Long userId) {
        return toResponse(requireUser(userId));
    }

    @Override
    @Transactional
    public AdminUserResponse updateUser(Long userId, UpdateProfileRequest request) {
        requireUser(userId);
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getRealName, request.realName().trim())
                .set(SysUser::getEmail, normalizeNullable(request.email()))
                .set(SysUser::getPhone, normalizeNullable(request.phone())));
        return toResponse(userMapper.selectById(userId));
    }

    @Override
    @Transactional
    public AdminUserResponse updateStatus(Long userId, UpdateUserStatusRequest request) {
        validateStatus(request.status());
        SysUser user = requireUser(userId);
        if (UserRole.ADMIN.name().equals(user.getRole()) && request.status() == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "管理员账号不能在此处停用，避免系统失去管理入口");
        }
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getStatus, request.status()));
        return toResponse(userMapper.selectById(userId));
    }

    @Override
    @Transactional
    public ResetPasswordResponse resetPassword(Long userId) {
        SysUser user = requireUser(userId);
        String newPassword = DEFAULT_RESET_PASSWORD;
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getPasswordHash, passwordEncoder.encode(newPassword)));
        return new ResetPasswordResponse(user.getId(), user.getUsername(), newPassword);
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private void validateStatus(Integer status) {
        if (status != null && status != 0 && status != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "账号状态只能为0或1");
        }
    }

    private String normalizeRole(String role) {
        if (!StringUtils.hasText(role)) {
            return null;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        boolean valid = Arrays.stream(UserRole.values()).anyMatch(item -> item.name().equals(normalized));
        if (!valid) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "角色只能是 ADMIN、TEACHER 或 STUDENT");
        }
        return normalized;
    }

    private String normalizeNullable(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private AdminUserResponse toResponse(SysUser user) {
        return new AdminUserResponse(
                user.getId(), user.getUsername(), user.getRole(), user.getRealName(), user.getStudentNo(),
                user.getEmail(), user.getPhone(), user.getStatus(), user.getLastLoginAt(),
                user.getCreatedAt(), user.getUpdatedAt()
        );
    }

}
