package com.courseplatform.module.assignment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.assignment.dto.AssignmentRosterItemResponse;
import com.courseplatform.module.assignment.entity.AssignmentSubmission;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.context.annotation.Profile;

import java.time.LocalDateTime;
import java.util.List;

/** 提交按唯一键原子覆盖；批改只更新已有记录，不会替学生生成提交。 */
@Mapper
@Profile("!shell")
public interface AssignmentSubmissionMapper extends BaseMapper<AssignmentSubmission> {
    @Select("""
            SELECT id, assignment_id, student_id, content, submitted_at, score, comment, graded_by, graded_at
            FROM assignment_submission WHERE assignment_id = #{assignmentId} AND student_id = #{studentId}
            """)
    AssignmentSubmission find(@Param("assignmentId") long assignmentId, @Param("studentId") long studentId);

    @Select("SELECT EXISTS(SELECT 1 FROM assignment_submission WHERE assignment_id = #{assignmentId})")
    boolean hasAny(@Param("assignmentId") long assignmentId);

    @Insert("""
            INSERT INTO assignment_submission (assignment_id, student_id, content, submitted_at)
            VALUES (#{assignmentId}, #{studentId}, #{content}, #{submittedAt})
            ON DUPLICATE KEY UPDATE content = #{content}, submitted_at = #{submittedAt},
                score = NULL, comment = NULL, graded_by = NULL, graded_at = NULL
            """)
    int upsertLatest(@Param("assignmentId") long assignmentId, @Param("studentId") long studentId,
                     @Param("content") String content, @Param("submittedAt") LocalDateTime submittedAt);

    @Update("""
            UPDATE assignment_submission
            SET score = #{score}, comment = #{comment,jdbcType=VARCHAR}, graded_by = #{grader}, graded_at = #{gradedAt}
            WHERE assignment_id = #{assignmentId} AND student_id = #{studentId}
            """)
    int stampGrade(@Param("assignmentId") long assignmentId, @Param("studentId") long studentId,
                   @Param("score") int score, @Param("comment") String comment,
                   @Param("grader") long grader, @Param("gradedAt") LocalDateTime gradedAt);

    long countRoster(@Param("assignmentId") long assignmentId, @Param("classId") long classId);

    List<AssignmentRosterItemResponse> selectRoster(@Param("assignmentId") long assignmentId,
            @Param("classId") long classId, @Param("offset") long offset, @Param("limit") long limit);
}
