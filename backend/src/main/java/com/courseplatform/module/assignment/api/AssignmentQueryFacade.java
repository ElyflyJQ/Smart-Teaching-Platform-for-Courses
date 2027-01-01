package com.courseplatform.module.assignment.api;

import java.util.List;

/** 作业只读查询端口，供其他模块通过内部调用读取课程关联的作业。 */
public interface AssignmentQueryFacade {

    /** 查询该课程的全部作业，按截止时间倒序，同截止时间按 ID 倒序；无作业时返回空列表。 */
    List<AssignmentBrief> findByCourseId(long courseId);

    /** 判断指定课班下是否有作业，不限截止时间或提交状态。 */
    boolean existsByCourseIdAndClassId(long courseId, long classId);
}
