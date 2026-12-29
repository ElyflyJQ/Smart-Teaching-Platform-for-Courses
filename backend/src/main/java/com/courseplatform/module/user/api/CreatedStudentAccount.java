package com.courseplatform.module.user.api;

/**
 * 批量导入时新建学生账号的返回信息（成员 A）。
 *
 * <p>initialPassword 是新建学生账号的默认初始密码，当前固定为 123456，供教师告知学生；
 * 数据库只保存 BCrypt 哈希，服务端日志不得打印该字段。学生首次登录后应尽快修改。</p>
 */
public record CreatedStudentAccount(
        Long id,
        String username,
        String studentNo,
        String realName,
        String initialPassword
) {
}
