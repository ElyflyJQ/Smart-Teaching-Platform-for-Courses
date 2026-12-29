package com.courseplatform.module.schoolclass.dto;

/**
 * 批量导入成功明细（成员 A）。
 *
 * <p>initialPassword 为新建学生账号的默认初始密码（当前固定 123456），数据库只存 BCrypt 哈希；
 * 教师应将默认密码告知学生，并提醒学生首次登录后及时修改。</p>
 */
public record StudentImportSuccess(
        String studentNo,
        String realName,
        String username,
        String initialPassword
) {
}
