package com.courseplatform.module.user.dto;

/**
 * 管理员重置密码响应（成员 A）。
 *
 * <p>新密码为统一默认重置密码 123456，本次响应仍返回该值供前端提示；
 * 服务端只保存 BCrypt 哈希。管理员应提醒用户登录后自行修改。</p>
 */
public record ResetPasswordResponse(Long userId, String username, String newPassword) {
}
