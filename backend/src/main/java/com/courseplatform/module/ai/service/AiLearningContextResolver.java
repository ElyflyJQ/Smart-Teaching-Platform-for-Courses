package com.courseplatform.module.ai.service;

import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.assignment.api.AssignmentLearningContext;
import com.courseplatform.module.assignment.api.AssignmentLearningQueryFacade;
import com.courseplatform.module.course.api.CourseQueryFacade;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 访问业务上下文只走对方的 API；身份来自已经验证的 JWT。 */
@Component
@Profile("!shell")
class AiLearningContextResolver {
    private final AssignmentLearningQueryFacade assignments;
    private final CourseQueryFacade courses;

    AiLearningContextResolver(AssignmentLearningQueryFacade assignments, CourseQueryFacade courses) {
        this.assignments = assignments;
        this.courses = courses;
    }

    Context resolve(Long courseId, Long assignmentId, long studentId) {
        if (assignmentId != null) {
            var assignment = assignments.requireVisibleForStudent(assignmentId, studentId);
            if (courseId != null && !courseId.equals(assignment.courseId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "作业不属于关联课程");
            }
            // 作业门面已同时检查课程、班级绑定与学生在班。
            return new Context(assignment.courseId(), assignment, null);
        }
        if (courseId != null) {
            var course = courses.requireVisibleForStudent(courseId, studentId);
            return new Context(course.id(), null, course.name());
        }
        return new Context(null, null, null);
    }

    record Context(Long courseId, AssignmentLearningContext assignment, String courseName) {
        Long assignmentId() {
            return assignment == null ? null : assignment.id();
        }

        String assignmentSnapshot() {
            if (assignment == null) return null;
            return "标题：" + assignment.title() + "\n要求：\n" + assignment.requirement()
                    + "\n截止时间（北京时间）：" + assignment.deadline();
        }
    }
}
