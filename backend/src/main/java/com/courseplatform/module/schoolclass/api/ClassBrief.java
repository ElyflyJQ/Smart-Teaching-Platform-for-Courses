package com.courseplatform.module.schoolclass.api;

/**
 * 班级只读快照（schoolclass 模块对外端口，成员 C 新增，供 exam 模块使用）。
 *
 * <p>只包含考试关联班级、展示班级名称与统计应交人数所需的字段，不包含学生名单等敏感信息。</p>
 *
 * @param id           班级主键
 * @param name         班级名称
 * @param grade        年级
 * @param major        专业
 * @param studentCount 当前班级学生人数
 */
public record ClassBrief(Long id, String name, String grade, String major, long studentCount) {
}
