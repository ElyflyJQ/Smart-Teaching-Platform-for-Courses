package com.courseplatform.module.question.api;

import java.util.Collection;
import java.util.List;

/**
 * 题目只读查询端口（question 模块对外接口，供 exam 模块使用）。
 *
 * <p>作用：考试模块组卷时需要校验题目归属、读取题干/选项/答案用于作答页与自动判分，
 * 结果分析时需要题目所属题型与难度；这些数据只通过本接口只读获取。</p>
 */
public interface QuestionQueryFacade {

    /** 按题目 ID 批量查询题目快照；不存在的 ID 不会出现在结果中。 */
    List<QuestionBrief> findQuestions(Collection<Long> questionIds);
}
