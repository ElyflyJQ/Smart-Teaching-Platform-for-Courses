package com.courseplatform.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security 骨架配置。
 *
 * <p>重要：当前是“外壳预览”配置，所有请求暂时放行，仅用于打开 Swagger 和占位接口；
 * 不包含任何真实认证能力，也不能直接作为最终安全配置上线。</p>
 *
 * <p>成员 A 实现用户模块时应在这里替换为 JWT 认证过滤器，并按角色和数据归属加授权规则：
 * 公共接口仅开放登录/注册；其余 /api/** 需认证；管理接口限 ADMIN，教师/学生资源在业务层校验。</p>
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain scaffoldSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
        return http.build();
    }

    /**
     * 统一密码编码器。
     * 作用：留给 A 的用户模块在注册、重置密码时使用 BCrypt；骨架阶段不写入任何密码。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

