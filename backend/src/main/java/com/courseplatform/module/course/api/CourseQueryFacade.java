package com.courseplatform.module.course.api;

/** 查询学生可见的课程；不对调用方暴露课程 Mapper。 */
public interface CourseQueryFacade {
    CourseLearningContext requireVisibleForStudent(long courseId, long studentId);
}
