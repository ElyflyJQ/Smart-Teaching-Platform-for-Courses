package com.courseplatform.module.ai.dto;

import java.time.LocalDateTime;

/** 列表不返回消息或作业要求。失去关联权限时隐藏标题和绑定。 */
public record AiConversationSummary(Long id, String title, Long courseId, Long assignmentId,
                                    String assignmentTitle, LocalDateTime updatedAt) {}
