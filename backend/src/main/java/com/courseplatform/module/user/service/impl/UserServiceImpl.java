package com.courseplatform.module.user.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.user.api.CreatedStudentAccount;
import com.courseplatform.module.user.api.TeacherOption;
import com.courseplatform.module.user.api.UserAccountFacade;
import com.courseplatform.module.user.api.UserAccountInfo;
import com.courseplatform.module.user.dto.ChangePasswordRequest;
import com.courseplatform.module.user.dto.LoginRequest;
import com.courseplatform.module.user.dto.LoginResponse;
import com.courseplatform.module.user.dto.TeacherRegisterRequest;
import com.courseplatform.module.user.dto.UpdateProfileRequest;
import com.courseplatform.module.user.dto.UserProfileResponse;
import com.courseplatform.module.user.entity.SysUser;
import com.courseplatform.module.user.enums.UserRole;
import com.courseplatform.module.user.mapper.UserMapper;
import com.courseplatform.module.user.service.UserService;
import com.courseplatform.security.jwt.JwtTokenProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 用户与认证业务实现（成员 A）。
 *
 * <p>负责教师自助注册、教师/学生/管理员登录、JWT 签发、个人信息与改密，
 * 并向 schoolclass 模块暴露受控的 UserAccountFacade。只在非 shell profile 加载，
 * 因而无数据库的纯前端外壳预览仍可启动。</p>
 */
@Service
@Profile("!shell")
public class UserServiceImpl implements UserService, UserAccountFacade {

    private static final int STATUS_ENABLED = 1;
    private static final Pattern STUDENT_NO_PATTERN = Pattern.compile("^[A-Za-z0-9]{4,32}$");
    /**
     * 新建学生账号的默认初始密码。
     * 按课程小组要求统一为 123456，方便教师告知学生；学生首次登录后应尽快在个人中心修改。
     */
    public static final String DEFAULT_STUDENT_INITIAL_PASSWORD = "123456";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public UserServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtTokenProvider jwtTokenProvider) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    @Transactional
    public UserProfileResponse registerTeacher(TeacherRegisterRequest request) {
        String username = request.username().trim();
        String realName = request.realName().trim();
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已被使用，请更换一个用户名");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.TEACHER.name());
        user.setRealName(realName);
        user.setEmail(normalizeNullable(request.email()));
        user.setPhone(normalizeNullable(request.phone()));
        user.setStatus(STATUS_ENABLED);
        userMapper.insert(user);
        return toProfile(userMapper.selectById(user.getId()));
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        // 账号不存在与密码错误返回同一提示，避免用户名枚举。
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!Integer.valueOf(STATUS_ENABLED).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已停用，请联系管理员");
        }
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), user.getRole());
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        return new LoginResponse(token, "Bearer", jwtTokenProvider.getExpirationSeconds(), toProfile(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        return toProfile(requireUser(userId));
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        requireUser(userId);
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getRealName, request.realName().trim())
                .set(SysUser::getEmail, normalizeNullable(request.email()))
                .set(SysUser::getPhone, normalizeNullable(request.phone())));
        return toProfile(userMapper.selectById(userId));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SysUser user = requireUser(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "原密码不正确");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userMapper.updateById(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherOption> listTeachers() {
        return userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getRole, UserRole.TEACHER.name())
                        .eq(SysUser::getStatus, STATUS_ENABLED)
                        .orderByAsc(SysUser::getRealName)
                        .orderByAsc(SysUser::getId))
                .stream()
                .map(user -> new TeacherOption(user.getId(), user.getUsername(), user.getRealName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherOption> listEnabledTeachers() {
        return listTeachers();
    }

    @Override
    @Transactional(readOnly = true)
    public UserAccountInfo findUserById(Long userId) {
        SysUser user = userMapper.selectById(userId);
        return user == null ? null : toAccountInfo(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserAccountInfo requireEnabledStudentByStudentNo(String studentNo) {
        String normalizedNo = studentNo == null ? "" : studentNo.trim();
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getStudentNo, normalizedNo));
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "未找到学号为 " + normalizedNo + " 的学生账号，请先导入名单建立账号");
        }
        if (!UserRole.STUDENT.name().equals(user.getRole())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该学号关联的账号不是学生角色");
        }
        if (!Integer.valueOf(STATUS_ENABLED).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该学生账号已停用，无法加入班级");
        }
        return toAccountInfo(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserAccountInfo requireEnabledTeacher(Long teacherId) {
        SysUser teacher = teacherId == null ? null : userMapper.selectById(teacherId);
        if (teacher == null || !UserRole.TEACHER.name().equals(teacher.getRole())
                || !Integer.valueOf(STATUS_ENABLED).equals(teacher.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "所选班主任不是启用中的教师账号");
        }
        return toAccountInfo(teacher);
    }

    @Override
    @Transactional
    public CreatedStudentAccount createStudentAccount(String studentNo, String realName) {
        String no = studentNo == null ? "" : studentNo.trim();
        String name = realName == null ? "" : realName.trim();
        if (!STUDENT_NO_PATTERN.matcher(no).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "学号须为4-32位字母或数字");
        }
        if (name.isEmpty() || name.length() > 50) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "姓名不能为空且不能超过50个字符");
        }
        Long studentNoExists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getStudentNo, no));
        if (studentNoExists != null && studentNoExists > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "学号 " + no + " 已存在，不能重复导入");
        }
        // 学生的登录用户名默认等于学号。
        Long usernameExists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, no));
        if (usernameExists != null && usernameExists > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名 " + no + " 已被占用，无法用学生学号建立账号");
        }

        String initialPassword = DEFAULT_STUDENT_INITIAL_PASSWORD;
        SysUser student = new SysUser();
        student.setUsername(no);
        student.setPasswordHash(passwordEncoder.encode(initialPassword));
        student.setRole(UserRole.STUDENT.name());
        student.setRealName(name);
        student.setStudentNo(no);
        student.setStatus(STATUS_ENABLED);
        userMapper.insert(student);
        return new CreatedStudentAccount(student.getId(), no, no, name, initialPassword);
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private UserProfileResponse toProfile(SysUser user) {
        return new UserProfileResponse(
                user.getId(), user.getUsername(), user.getRole(), user.getRealName(), user.getStudentNo(),
                user.getEmail(), user.getPhone(), user.getStatus(), user.getLastLoginAt(), user.getCreatedAt()
        );
    }

    private UserAccountInfo toAccountInfo(SysUser user) {
        return new UserAccountInfo(
                user.getId(), user.getUsername(), user.getRole(), user.getRealName(), user.getStudentNo(),
                user.getEmail(), user.getPhone(), user.getStatus()
        );
    }

    private String normalizeNullable(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

}
