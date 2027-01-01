package com.courseplatform.module.assignment.mapper;

import com.courseplatform.module.assignment.dto.AssignmentOptionsResponse.ClassOption;
import com.courseplatform.module.assignment.dto.AssignmentOptionsResponse.CourseOption;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.context.annotation.Profile;

import java.util.List;

/** 权限和候选项所需的只读查询，不维护课程、班级或成员表。 */
@Mapper
@Profile("!shell")
public interface AssignmentScopeMapper {
    @Select("SELECT teacher_id FROM course WHERE id = #{id}")
    Long findCourseOwner(@Param("id") long id);

    // 按课程模块相同的顺序，先锁课程，再锁课班关系。
    @Select("SELECT teacher_id FROM course WHERE id = #{id} LOCK IN SHARE MODE")
    Long lockCourseOwner(@Param("id") long id);

    @Select("SELECT EXISTS(SELECT 1 FROM school_class WHERE id = #{id})")
    boolean classExists(@Param("id") long id);

    // 锁定目标关系直到作业写入结束，避免校验时存在但保存前已解绑。
    @Select("SELECT class_id FROM course_class WHERE course_id = #{courseId} AND class_id = #{classId} LOCK IN SHARE MODE")
    Long lockCourseClass(@Param("courseId") long courseId, @Param("classId") long classId);

    @Select("""
            SELECT EXISTS (
                SELECT 1 FROM course_class cc
                JOIN class_student member ON member.class_id = cc.class_id
                JOIN sys_user u ON u.id = member.student_id AND u.role = 'STUDENT'
                WHERE cc.course_id = #{courseId} AND cc.class_id = #{classId} AND member.student_id = #{studentId}
            )
            """)
    boolean studentCanAccess(@Param("courseId") long courseId, @Param("classId") long classId,
                             @Param("studentId") long studentId);

    @Select("""
            SELECT c.id, c.name FROM course c
            WHERE (#{teacher} = TRUE AND c.teacher_id = #{userId}) OR
                (#{teacher} = FALSE AND EXISTS (
                    SELECT 1 FROM course_class cc JOIN class_student member ON member.class_id = cc.class_id
                    WHERE cc.course_id = c.id AND member.student_id = #{userId}
                ))
            ORDER BY c.name, c.id
            """)
    List<CourseOption> selectCourses(@Param("userId") long userId, @Param("teacher") boolean teacher);

    @Select("SELECT c.id, c.name FROM course c ORDER BY c.name, c.id")
    List<CourseOption> selectAllCourses();

    @Select("""
            SELECT c.id AS course_id, sc.id, sc.name, sc.grade, sc.major
            FROM course_class cc JOIN course c ON c.id = cc.course_id
            JOIN school_class sc ON sc.id = cc.class_id
            WHERE (#{teacher} = TRUE AND c.teacher_id = #{userId}) OR
                (#{teacher} = FALSE AND EXISTS (
                    SELECT 1 FROM class_student member
                    WHERE member.class_id = sc.id AND member.student_id = #{userId}
                ))
            ORDER BY sc.grade, sc.major, sc.name, sc.id, c.id
            """)
    List<ClassOption> selectClasses(@Param("userId") long userId, @Param("teacher") boolean teacher);

    @Select("""
            SELECT c.id AS course_id, sc.id, sc.name, sc.grade, sc.major
            FROM course_class cc JOIN course c ON c.id = cc.course_id
            JOIN school_class sc ON sc.id = cc.class_id
            ORDER BY sc.grade, sc.major, sc.name, sc.id, c.id
            """)
    List<ClassOption> selectAllClasses();
}
