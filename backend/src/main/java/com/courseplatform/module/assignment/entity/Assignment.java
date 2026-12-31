package com.courseplatform.module.assignment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/** 作业表映射；创建和更新时间由数据库维护。 */
@TableName("assignment")
public class Assignment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long courseId;
    private Long classId;
    private String title;
    private String requirement;
    private LocalDateTime startAt;
    private LocalDateTime deadline;
    private Long createdBy;

    protected Assignment() {}

    public Assignment(Long courseId, Long classId, String title, String requirement,
                      LocalDateTime startAt, LocalDateTime deadline, Long createdBy) {
        this.courseId = courseId;
        this.classId = classId;
        this.title = title;
        this.requirement = requirement;
        this.startAt = startAt;
        this.deadline = deadline;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCourseId() { return courseId; }
    public Long getClassId() { return classId; }
    public String getTitle() { return title; }
    public String getRequirement() { return requirement; }
    public LocalDateTime getStartAt() { return startAt; }
    public LocalDateTime getDeadline() { return deadline; }
    public Long getCreatedBy() { return createdBy; }
}
