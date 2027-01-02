package com.courseplatform.module.assignment.dto;

/** 学生只拿到自己的提交；教师通过名单接口读取提交。 */
public record AssignmentDetailResponse(
        AssignmentListItemResponse assignment, String requirement, AssignmentSubmissionResponse mySubmission,
        java.util.List<com.courseplatform.module.knowledge.api.KnowledgeLinks.Chapter> knowledge
) {}
