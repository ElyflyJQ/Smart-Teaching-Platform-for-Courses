package com.courseplatform.module.exam.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;

/**
 * exam_question 表实体（成员 C），试卷题目与分值，联合主键 (exam_id, question_id)。
 */
@TableName("exam_question")
public class ExamQuestion {

    private Long examId;
    private Long questionId;
    private BigDecimal score;
    private Integer sortOrder;

    public Long getExamId() {
        return examId;
    }

    public void setExamId(Long examId) {
        this.examId = examId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
