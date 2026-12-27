package com.courseplatform.module.user.api;

/**
 * 班主任下拉选项（user 模块对外只读 DTO）。
 *
 * <p>只暴露启用中的教师账号必要信息，不包含密码哈希、联系方式等敏感资料。</p>
 */
public record TeacherOption(Long id, String username, String realName) {
}

