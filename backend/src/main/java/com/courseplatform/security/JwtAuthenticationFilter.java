package com.courseplatform.security;

import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.module.user.api.UserAccountFacade;
import com.courseplatform.module.user.api.UserAccountInfo;
import com.courseplatform.security.jwt.JwtTokenProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器（成员 A）。
 *
 * <p>作用：从 Authorization: Bearer &lt;token&gt; 读取并校验令牌，随后通过
 * UserAccountFacade 回查账号是否存在且启用，并以数据库当前角色建立 SecurityContext。
 * 这样管理员停用账号后，旧 JWT 也不能继续访问。无令牌、令牌无效或账号停用时保持匿名，
 * 后续由 SecurityConfig 的 EntryPoint 对受保护资源返回 401。不打印原始令牌。</p>
 *
 * <p>本类由 SecurityConfig 手动实例化并加入过滤链，不注册为普通 Servlet Filter，避免重复执行。</p>
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final List<String> ROLES = List.of("ADMIN", "TEACHER", "STUDENT");

    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectProvider<UserAccountFacade> userAccountFacadeProvider;

    public JwtAuthenticationFilter(
            JwtTokenProvider jwtTokenProvider,
            ObjectProvider<UserAccountFacade> userAccountFacadeProvider
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userAccountFacadeProvider = userAccountFacadeProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            try {
                JwtTokenProvider.JwtPayload payload = jwtTokenProvider.parseToken(token);
                if (ROLES.contains(payload.role())) {
                    // shell 预览不加载 UserAccountFacade；真实 local 模式必须回查当前账号状态与角色。
                    UserAccountFacade userAccounts = userAccountFacadeProvider.getIfAvailable();
                    if (userAccounts != null) {
                        UserAccountInfo account = userAccounts.findUserById(payload.userId());
                        if (account != null && Integer.valueOf(1).equals(account.status()) && ROLES.contains(account.role())) {
                            LoginUser principal = new LoginUser(account.id(), account.username(), account.role());
                            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                    principal,
                                    null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + account.role()))
                            );
                            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        }
                    }
                }
            } catch (BusinessException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
