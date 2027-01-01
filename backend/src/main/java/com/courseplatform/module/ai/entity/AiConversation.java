package com.courseplatform.module.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/** 会话归属与审计字段；revision 用于拒绝过期的并发写入。 */
@TableName("ai_conversation")
public class AiConversation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long courseId;
    private Long assignmentId;
    private String title;
    private Long createdBy;
    private long revision;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected AiConversation() {}

    public AiConversation(long userId, Long courseId, Long assignmentId, String title, LocalDateTime now) {
        this.userId = userId;
        this.courseId = courseId;
        this.assignmentId = assignmentId;
        this.title = title;
        this.createdBy = userId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public Long getCourseId() { return courseId; }
    public Long getAssignmentId() { return assignmentId; }
    public String getTitle() { return title; }
    public long getRevision() { return revision; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
