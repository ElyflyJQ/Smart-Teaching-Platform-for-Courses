package com.courseplatform.module.schoolclass.dto;

import java.time.LocalDateTime;

/**
 * 班级名单中的学生条目（成员 A）。
 *
 * <p>只返回学生必要资料与加入班级时间，不包含密码哈希。</p>
 */
public record StudentMemberResponse(
        Long id,
        String username,
        String studentNo,
        String realName,
        String email,
        String phone,
        Integer status,
        LocalDateTime joinedAt
) {
}

