package com.courseplatform.module.course.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.context.annotation.Profile;

import java.util.List;

/** 关联表使用双列主键，避免将任意一列当作 MyBatis-Plus 单列主键。 */
@Mapper
@Profile("!shell")
public interface CourseClassMapper {

    @Select("SELECT class_id FROM course_class WHERE course_id = #{courseId} ORDER BY class_id")
    List<Long> selectClassIds(@Param("courseId") long courseId);

    @Delete("""
            <script>
            DELETE FROM course_class WHERE course_id = #{courseId} AND class_id IN
            <foreach collection="classIds" item="classId" open="(" separator="," close=")">
                #{classId}
            </foreach>
            </script>
            """)
    int deleteLinks(@Param("courseId") long courseId, @Param("classIds") List<Long> classIds);

    @Insert("""
            <script>
            INSERT INTO course_class (course_id, class_id) VALUES
            <foreach collection="classIds" item="classId" separator=",">
                (#{courseId}, #{classId})
            </foreach>
            </script>
            """)
    int insertLinks(@Param("courseId") long courseId, @Param("classIds") List<Long> classIds);
}
