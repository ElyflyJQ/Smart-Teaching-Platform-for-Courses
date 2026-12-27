package com.courseplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 课程智慧教学平台后端启动类。
 *
 * <p>作用：启动 Spring Boot 模块化单体应用，扫描公共层、安全配置与 module 下的业务模块。
 * 默认 profile 为 shell（不连接数据库，仅查看壳与占位）；设置
 * SPRING_PROFILES_ACTIVE=local 后连接 MySQL、启用 Flyway，并加载 A 的真实认证与班级业务。</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class PlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlatformApplication.class, args);
    }
}
