package com.courseplatform.module.exam.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/**
 * exam_class 表实体（成员 C），考试与班级的关联，联合主键 (exam_id, class_id)。
 */
@TableName("exam_class")
public class ExamClass {

    private Long examId;
    private Long classId;

    public Long getExamId() {
        return examId;
    }

    public void setExamId(Long examId) {
        this.examId = examId;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }
}
