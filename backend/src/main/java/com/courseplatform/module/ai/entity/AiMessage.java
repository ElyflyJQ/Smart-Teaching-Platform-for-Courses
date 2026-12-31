package com.courseplatform.module.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/** 消息始终是纯文本；题目快照不下发客户端。 */
@TableName("ai_message")
public class AiMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private String role;
    private String content;
    private String assignmentSnapshot;
    private LocalDateTime createdAt;

    protected AiMessage() {}

    public AiMessage(long conversationId, String role, String content, String assignmentSnapshot, LocalDateTime now) {
        this.conversationId = conversationId;
        this.role = role;
        this.content = content;
        this.assignmentSnapshot = assignmentSnapshot;
        this.createdAt = now;
    }

    public Long getId() { return id; }
    public Long getConversationId() { return conversationId; }
    public String getRole() { return role; }
    public String getContent() { return content; }
    public String getAssignmentSnapshot() { return assignmentSnapshot; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
