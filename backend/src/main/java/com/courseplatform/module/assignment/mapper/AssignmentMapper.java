package com.courseplatform.module.assignment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.assignment.entity.Assignment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.context.annotation.Profile;

import java.util.List;

/** 直接写作业表；列表联查课程/班级时只读，不触及其它模块的业务写入。 */
@Mapper
@Profile("!shell")
public interface AssignmentMapper extends BaseMapper<Assignment> {
    long countVisible(@Param("q") AssignmentSearch query);

    List<AssignmentSummaryRow> selectVisible(@Param("q") AssignmentSearch query,
                                            @Param("offset") long offset, @Param("limit") long limit);

    AssignmentSummaryRow selectSummary(@Param("id") long id, @Param("studentId") Long studentId);

    @Select("""
            SELECT id, course_id, class_id, title, requirement, start_at, deadline, created_by
            FROM assignment WHERE id = #{id} FOR UPDATE
            """)
    Assignment lockById(@Param("id") long id);

    @Update("""
            UPDATE assignment SET course_id = #{a.courseId}, class_id = #{a.classId},
                title = #{a.title}, requirement = #{a.requirement}, start_at = #{a.startAt}, deadline = #{a.deadline}
            WHERE id = #{a.id}
            """)
    int updateDefinition(@Param("a") Assignment assignment);
}
