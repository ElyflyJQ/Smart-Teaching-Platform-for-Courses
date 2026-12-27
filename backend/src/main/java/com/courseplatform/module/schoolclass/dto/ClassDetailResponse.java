package com.courseplatform.module.schoolclass.dto;

import java.util.List;

/**
 * 班级详情响应（成员 A）。
 *
 * <p>包含班级基本信息、班主任名称、学生人数与完整学生名单。
 * 关联课程列表归 course 模块，由后续课程接口/前端单独聚合，不在本响应中伪造。</p>
 */
public record ClassDetailResponse(
        ClassListItemResponse basic,
        List<StudentMemberResponse> students
) {
}

