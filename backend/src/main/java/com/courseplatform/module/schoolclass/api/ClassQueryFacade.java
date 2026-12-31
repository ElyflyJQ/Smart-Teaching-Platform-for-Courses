package com.courseplatform.module.schoolclass.api;

import java.util.Collection;
import java.util.List;

/**
 * 班级只读查询端口（schoolclass 模块对外接口，成员 C 新增，供 exam 模块使用）。
 *
 * <p>作用：考试模块需要判断学生所在班级、校验考试关联班级是否存在并展示班级名称/人数，
 * 通过本接口只读获取，不直接注入 schoolclass 的 Mapper。实现类由 schoolclass 模块提供，
 * 只在非 shell profile 加载。</p>
 */
public interface ClassQueryFacade {

    /** 按学生账号查询其加入的班级 ID 列表；未加入任何班级时返回空列表。 */
    List<Long> findClassIdsByStudentId(Long studentId);

    /** 按班级 ID 批量查询班级快照；不存在的 ID 不会出现在结果中，结果按年级/专业/名称排序。 */
    List<ClassBrief> findClassBriefs(Collection<Long> classIds);
}
