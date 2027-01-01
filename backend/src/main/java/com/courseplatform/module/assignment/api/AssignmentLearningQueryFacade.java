package com.courseplatform.module.assignment.api;

/** 学习场景下的作业只读端口，返回题目之前必须检查学生在班。 */
public interface AssignmentLearningQueryFacade {
    AssignmentLearningContext requireVisibleForStudent(long assignmentId, long studentId);

    /** 教师只能读取本人负责课程的作业；管理员可读取全部作业。 */
    AssignmentLearningContext requireVisibleForStaff(long assignmentId, long operatorId, String operatorRole);
}
