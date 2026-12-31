package com.courseplatform.module.schoolclass.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 班级成员只读查询 Mapper（成员 C 新增，服务 ClassQueryFacade）。
 *
 * <p>作用：按学生反查所在班级，供 exam 模块判断学生能否参加考试；只做只读 SELECT，
 * 不修改 A 模块的任何表，也不改动 A 已有的 Mapper。</p>
 */
@Mapper
public interface ClassMembershipQueryMapper {

    @Select("SELECT class_id FROM class_student WHERE student_id = #{studentId} ORDER BY class_id")
    List<Long> findClassIdsByStudentId(@Param("studentId") Long studentId);
}
