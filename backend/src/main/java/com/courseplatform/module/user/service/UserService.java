package com.courseplatform.module.user.service;

import com.courseplatform.module.user.dto.ChangePasswordRequest;
import com.courseplatform.module.user.dto.LoginRequest;
import com.courseplatform.module.user.dto.LoginResponse;
import com.courseplatform.module.user.dto.TeacherRegisterRequest;
import com.courseplatform.module.user.dto.UpdateProfileRequest;
import com.courseplatform.module.user.dto.UserProfileResponse;
import com.courseplatform.module.user.api.TeacherOption;

import java.util.List;

/**
 * 用户与认证业务服务（成员 A）。
 *
 * <p>包含教师注册、登录、资料维护、修改密码以及教师查询。
 * 实现类为 UserServiceImpl，负责密码哈希、JWT 签发、账号状态校验和事务。</p>
 */
public interface UserService {

    /** 教师自助注册，角色固定为 TEACHER，返回安全资料。 */
    UserProfileResponse registerTeacher(TeacherRegisterRequest request);

    /** 校验用户名、密码、账号状态并签发 JWT。 */
    LoginResponse login(LoginRequest request);

    /** 查询当前登录用户资料。 */
    UserProfileResponse getProfile(Long userId);

    /** 修改当前用户本人可修改的资料字段。 */
    UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request);

    /** 校验旧密码后更新密码哈希。 */
    void changePassword(Long userId, ChangePasswordRequest request);

    /** 供创建班级页面选择班主任的教师选项。 */
    List<TeacherOption> listTeachers();
}
