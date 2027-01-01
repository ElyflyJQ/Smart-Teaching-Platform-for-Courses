package com.courseplatform.module.course.api;

import java.util.List;

/** 跨模块只读查询课程；不对调用方暴露课程 Mapper。 */
public interface CourseQueryFacade {
    CourseLearningContext requireVisibleForStudent(long courseId, long studentId);

    /** 教师只能读取本人负责的课程；管理员可读取全部课程。 */
    CourseLearningContext requireVisibleForStaff(long courseId, long operatorId, String operatorRole);

    /** 教师列出本人负责的课程，管理员列出全部课程；其他角色无权限。 */
    List<CourseLearningContext> listVisibleForStaff(long operatorId, String operatorRole);
}
