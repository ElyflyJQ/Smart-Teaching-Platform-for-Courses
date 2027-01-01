package com.courseplatform.module.assignment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/** 一条记录对应一个学生在一个作业上的最新提交。 */
@TableName("assignment_submission")
public class AssignmentSubmission {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long assignmentId;
    private Long studentId;
    private String content;
    private LocalDateTime submittedAt;
    private Integer score;
    private String comment;
    private Long gradedBy;
    private LocalDateTime gradedAt;

    public Long getId() { return id; }
    public Long getAssignmentId() { return assignmentId; }
    public Long getStudentId() { return studentId; }
    public String getContent() { return content; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Integer getScore() { return score; }
    public String getComment() { return comment; }
    public Long getGradedBy() { return gradedBy; }
    public LocalDateTime getGradedAt() { return gradedAt; }
}
