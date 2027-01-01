package com.courseplatform.module.assignment.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.assignment.dto.AssignmentDetailResponse;
import com.courseplatform.module.assignment.dto.AssignmentGradeRequest;
import com.courseplatform.module.assignment.dto.AssignmentListItemResponse;
import com.courseplatform.module.assignment.dto.AssignmentOptionsResponse;
import com.courseplatform.module.assignment.dto.AssignmentRosterItemResponse;
import com.courseplatform.module.assignment.dto.AssignmentSaveRequest;
import com.courseplatform.module.assignment.dto.AssignmentSubmissionResponse;
import com.courseplatform.module.assignment.dto.AssignmentSubmitRequest;
import com.courseplatform.module.assignment.enums.AssignmentStatus;
import com.courseplatform.module.assignment.enums.AssignmentSubmissionStatus;
import com.courseplatform.module.assignment.service.AssignmentService;
import com.courseplatform.security.LoginUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 作业接口只从认证上下文取操作者，角色和数据归属由 Service 校验。 */
@Tag(name = "作业管理（B）", description = "教师发作业和批改，学生提交文本并查看反馈")
@RestController
@RequestMapping("/api/assignments")
@Profile("!shell")
public class AssignmentController {

    private final AssignmentService service;

    public AssignmentController(AssignmentService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<AssignmentListItemResponse>> list(
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long courseId, @RequestParam(required = false) Long classId,
            @RequestParam(required = false) AssignmentStatus status,
            @RequestParam(required = false) AssignmentSubmissionStatus submissionStatus,
            @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.list(new PageQuery(page, size), courseId, classId, status,
                submissionStatus, operator));
    }

    @GetMapping("/options")
    public ApiResponse<AssignmentOptionsResponse> options(@AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.options(operator));
    }

    @GetMapping("/{id}")
    public ApiResponse<AssignmentDetailResponse> detail(@PathVariable("id") long id,
            @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.detail(id, operator));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AssignmentDetailResponse> create(@Valid @RequestBody AssignmentSaveRequest request,
            @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.create(request, operator));
    }

    @PutMapping("/{id}")
    public ApiResponse<AssignmentDetailResponse> update(@PathVariable("id") long id,
            @Valid @RequestBody AssignmentSaveRequest request, @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.update(id, request, operator));
    }

    @PutMapping("/{id}/submission")
    public ApiResponse<AssignmentSubmissionResponse> submit(@PathVariable("id") long id,
            @Valid @RequestBody AssignmentSubmitRequest request, @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.submit(id, request, operator));
    }

    @GetMapping("/{id}/submissions")
    public ApiResponse<PageResponse<AssignmentRosterItemResponse>> roster(@PathVariable("id") long id,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.roster(id, new PageQuery(page, size), operator));
    }

    @PutMapping("/{id}/submissions/{studentId}/grade")
    public ApiResponse<AssignmentSubmissionResponse> grade(@PathVariable("id") long id,
            @PathVariable("studentId") long studentId, @Valid @RequestBody AssignmentGradeRequest request,
            @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.grade(id, studentId, request, operator));
    }
}
