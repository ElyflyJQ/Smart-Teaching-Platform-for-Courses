package com.courseplatform.module.user.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.courseplatform.module.user.entity.SysUser;
import com.courseplatform.module.user.enums.UserRole;
import com.courseplatform.module.user.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 首次启动的管理员引导器（成员 A）。
 *
 * <p>作用：教师可以自助注册，但管理员不能通过公开接口注册。仅当数据库尚无 ADMIN 且
 * 环境变量提供了 BOOTSTRAP_ADMIN_USERNAME / BOOTSTRAP_ADMIN_PASSWORD 时，
 * 创建一个初始管理员（BCrypt 哈希）。已有管理员时幂等跳过；不会打印明文密码。</p>
 *
 * <p>只在非 shell profile 生效；若课程确认了更完整的管理员功能，再在此基础上扩展。</p>
 */
@Component
@Profile("!shell")
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;
    private final String realName;

    public AdminBootstrapRunner(
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin.username:}") String username,
            @Value("${app.bootstrap.admin.password:}") String password,
            @Value("${app.bootstrap.admin.real-name:系统管理员}") String realName
    ) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
        this.realName = realName;
    }

    @Override
    public void run(ApplicationArguments args) {
        Long adminCount = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getRole, UserRole.ADMIN.name()));
        if (adminCount != null && adminCount > 0) {
            return;
        }
        if (!StringUtils.hasText(username) && !StringUtils.hasText(password)) {
            log.info("未配置 BOOTSTRAP_ADMIN_USERNAME / BOOTSTRAP_ADMIN_PASSWORD，跳过初始管理员创建");
            return;
        }
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password) || password.length() < 8) {
            log.warn("初始管理员配置不完整：用户名不能为空、密码至少8位；本次跳过创建");
            return;
        }
        String normalizedUsername = username.trim();
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, normalizedUsername));
        if (exists != null && exists > 0) {
            log.warn("无法创建初始管理员：用户名 {} 已被其他账号占用", normalizedUsername);
            return;
        }
        SysUser admin = new SysUser();
        admin.setUsername(normalizedUsername);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(UserRole.ADMIN.name());
        admin.setRealName(StringUtils.hasText(realName) ? realName.trim() : "系统管理员");
        admin.setStatus(1);
        userMapper.insert(admin);
        log.info("已创建初始管理员账号 username={}（密码仅来自环境变量，未写入日志）", normalizedUsername);
    }
}

