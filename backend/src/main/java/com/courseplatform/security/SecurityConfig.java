package com.courseplatform.security;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.user.api.UserAccountFacade;
import com.courseplatform.security.jwt.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Spring Security 正式认证配置（成员 A）。
 *
 * <p>作用：建立无状态 JWT 认证链。登录/教师注册、Swagger、健康检查、静态前端与其它模块的
 * GET _shell 占位可用匿名访问；其余 /api/** 必须携带有效令牌。更细的角色权限由
 * Controller 的 @PreAuthorize 与服务层的班级归属校验共同完成。</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtTokenProvider jwtTokenProvider,
            ObjectProvider<UserAccountFacade> userAccountFacadeProvider,
            ObjectMapper objectMapper
    ) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(
                                "/", "/index.html", "/favicon.ico", "/assets/**", "/error",
                                "/actuator/health", "/actuator/info",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                                "/api/system/ping",
                                "/api/auth/login", "/api/auth/register/teacher"
                        ).permitAll()
                        // 其它模块当前仍是 501 占位接口；仅放行 GET _shell，A 模块此类占位已移除。
                        .requestMatchers(HttpMethod.GET, "/api/*/_shell").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, ex) ->
                                writeError(response, objectMapper, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, ex) ->
                                writeError(response, objectMapper, ErrorCode.FORBIDDEN))
                )
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtTokenProvider, userAccountFacadeProvider),
                        UsernamePasswordAuthenticationFilter.class
                );
        return http.build();
    }

    private void writeError(HttpServletResponse response, ObjectMapper objectMapper, ErrorCode errorCode)
            throws IOException {
        response.setStatus(errorCode.getStatus().value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.failure(errorCode));
    }

    /** 统一密码编码器：注册、学生初始密码与改密均使用 BCrypt。 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
