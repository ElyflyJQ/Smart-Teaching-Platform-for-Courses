package com.courseplatform.module.user.service;

import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.user.dto.AdminUserResponse;
import com.courseplatform.module.user.dto.ResetPasswordResponse;
import com.courseplatform.module.user.dto.UpdateProfileRequest;
import com.courseplatform.module.user.dto.UpdateUserStatusRequest;

/**
 * 管理员用户管理业务接口（成员 A）。
 *
 * <p>只对 ADMIN 开放：分页列表/条件筛选、查看账号、编辑基础资料、启用/停用、重置密码为默认密码 123456。
 * 不提供物理删除和角色/用户名/学号修改，避免破坏班级、作业等历史关系。</p>
 */
public interface AdminUserService {

    PageResponse<AdminUserResponse> listUsers(long page, long size, String keyword, String role, Integer status);

    AdminUserResponse getUser(Long userId);

    AdminUserResponse updateUser(Long userId, UpdateProfileRequest request);

    AdminUserResponse updateStatus(Long userId, UpdateUserStatusRequest request);

    ResetPasswordResponse resetPassword(Long userId);
}
