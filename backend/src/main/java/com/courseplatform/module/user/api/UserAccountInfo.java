package com.courseplatform.module.user.api;

/**
 * 用户模块向其它模块提供的只读账号快照（成员 A）。
 *
 * <p>不包含密码哈希；schoolclass 等模块通过 UserAccountFacade 获取，不能直接注入 UserMapper。</p>
 */
public record UserAccountInfo(
        Long id,
        String username,
        String role,
        String realName,
        String studentNo,
        String email,
        String phone,
        Integer status
) {
}

