package com.courseplatform.module.user.enums;

/**
 * 平台固定用户角色。
 *
 * <p>作用：统一数据库 sys_user.role、JWT claims 与 Spring Security ROLE_ 权限表达式，
 * 避免各层散落字符串常量。</p>
 */
public enum UserRole {
    ADMIN,
    TEACHER,
    STUDENT
}

