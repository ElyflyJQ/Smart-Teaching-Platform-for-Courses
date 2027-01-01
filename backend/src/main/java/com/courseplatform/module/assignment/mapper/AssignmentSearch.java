package com.courseplatform.module.assignment.mapper;

import com.courseplatform.module.assignment.enums.AssignmentStatus;
import com.courseplatform.module.assignment.enums.AssignmentSubmissionStatus;

import java.time.LocalDateTime;

/** SQL 分页与总数共享相同权限范围、筛选条件和当前时刻。 */
public record AssignmentSearch(
        long operatorId, boolean teacher, boolean admin, Long courseId, Long classId, AssignmentStatus status,
        AssignmentSubmissionStatus submissionStatus, LocalDateTime now
) {}
