package com.courseplatform.module.schoolclass.mapper;

import com.courseplatform.module.schoolclass.entity.ClassStudent;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * class_student 关系表 Mapper（成员 A）。
 *
 * <p>作用：按班级添加/移除学生、统计人数与读取名单；联合主键重复插入会由数据库唯一约束拦截。</p>
 */
@Mapper
public interface ClassStudentMapper {

    @Insert("INSERT INTO class_student (class_id, student_id) VALUES (#{classId}, #{studentId})")
    int insertMembership(@Param("classId") Long classId, @Param("studentId") Long studentId);

    @Delete("DELETE FROM class_student WHERE class_id = #{classId} AND student_id = #{studentId}")
    int deleteMembership(@Param("classId") Long classId, @Param("studentId") Long studentId);

    @Select("SELECT COUNT(*) FROM class_student WHERE class_id = #{classId}")
    long countByClassId(@Param("classId") Long classId);

    @Select("SELECT class_id AS classId, student_id AS studentId, joined_at AS joinedAt " +
            "FROM class_student WHERE class_id = #{classId} ORDER BY joined_at, student_id")
    List<ClassStudent> findByClassId(@Param("classId") Long classId);
}
