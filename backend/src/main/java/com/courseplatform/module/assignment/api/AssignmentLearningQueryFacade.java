package com.courseplatform.module.assignment.api;

/** 学习场景下的作业只读端口，返回题目之前必须检查学生在班。 */
public interface AssignmentLearningQueryFacade {
    AssignmentLearningContext requireVisibleForStudent(long assignmentId, long studentId);
}
