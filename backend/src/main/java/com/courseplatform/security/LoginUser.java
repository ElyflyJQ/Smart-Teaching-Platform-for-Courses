package com.courseplatform.security;

/**
 * 已通过 JWT 验证的当前登录用户主体（Spring Security principal）。
 *
 * <p>控制器方法可用 @AuthenticationPrincipal LoginUser user 注入；
 * 服务层传入 userId/role 完成数据归属校验。</p>
 */
public record LoginUser(Long userId, String username, String role) {
}

