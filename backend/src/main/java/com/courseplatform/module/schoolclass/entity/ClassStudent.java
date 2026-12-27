package com.courseplatform.module.schoolclass.entity;

import java.time.LocalDateTime;

/**
 * class_student 表实体（成员 A）。
 *
 * <p>作用：表示班级与学生账号的成员关系。主键为 classId + studentId 联合主键；
 * 移除学生只删除关系行，不删除 sys_user 账号。</p>
 */
public class ClassStudent {

    private Long classId;
    private Long studentId;
    private LocalDateTime joinedAt;

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}

