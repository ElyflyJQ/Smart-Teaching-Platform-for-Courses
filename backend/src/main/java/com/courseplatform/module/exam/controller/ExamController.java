package com.courseplatform.module.exam.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.module.exam.dto.ExamAnalysisResponse;
import com.courseplatform.module.exam.dto.ExamCreateRequest;
import com.courseplatform.module.exam.dto.ExamDetailResponse;
import com.courseplatform.module.exam.dto.ExamListItemResponse;
import com.courseplatform.module.exam.dto.ExamResultResponse;
import com.courseplatform.module.exam.dto.ExamSubmitRequest;
import com.courseplatform.module.exam.dto.ExamUpdateRequest;
import com.courseplatform.module.exam.dto.GradeRequest;
import com.courseplatform.module.exam.dto.StudentExamDetailResponse;
import com.courseplatform.module.exam.dto.StudentExamListItemResponse;
import com.courseplatform.module.exam.dto.SubmissionDetailResponse;
import com.courseplatform.module.exam.dto.SubmissionListItemResponse;
import com.courseplatform.module.exam.service.ExamService;
import com.courseplatform.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 考试管理接口（成员 C）。
 *
 * <p>教师端接口在 /api/exams 下，教师只能操作自己创建的考试，管理员可操作全部考试；
 * 学生端接口在 /api/exams/student 下，要求 STUDENT 角色，只能看到自己班级关联的考试。</p>
 */
@Tag(name = "考试管理（C）", description = "考试列表、创建组卷、详情、学生作答与结果分析")
@RestController
@RequestMapping("/api/exams")
@Profile("!shell")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    // ==================== 教师端 ====================

    @Operation(summary = "我创建的考试列表", description = "可按课程、状态、名称关键词过滤")
    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<List<ExamListItemResponse>> listExams(
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.listExams(
                loginUser.userId(), courseName, status, keyword, loginUser.role()));
    }

    @Operation(summary = "新建考试并组卷", description = "关联班级必须是存在的班级，题目必须是本人创建的题目")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<ExamDetailResponse> createExam(
            @Valid @RequestBody ExamCreateRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.createExam(loginUser.userId(), request, loginUser.role()));
    }

    @Operation(summary = "考试详情", description = "含关联班级、试卷题目与分值、答案")
    @GetMapping("/{examId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<ExamDetailResponse> getExam(
            @PathVariable Long examId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.getExam(loginUser.userId(), examId, loginUser.role()));
    }

    @Operation(summary = "编辑考试", description = "只有未开始且无人交卷的考试可以编辑")
    @PutMapping("/{examId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<ExamDetailResponse> updateExam(
            @PathVariable Long examId,
            @Valid @RequestBody ExamUpdateRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.updateExam(
                loginUser.userId(), examId, request, loginUser.role()));
    }

    @Operation(summary = "删除考试", description = "只有未开始且无人交卷的考试可以删除")
    @DeleteMapping("/{examId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<Void> deleteExam(
            @PathVariable Long examId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        examService.deleteExam(loginUser.userId(), examId, loginUser.role());
        return ApiResponse.success(null);
    }

    @Operation(summary = "考试交卷列表", description = "按交卷时间升序，含待批阅主观题数量")
    @GetMapping("/{examId}/submissions")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<List<SubmissionListItemResponse>> listSubmissions(
            @PathVariable Long examId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.listSubmissions(
                loginUser.userId(), examId, loginUser.role()));
    }

    @Operation(summary = "交卷详情", description = "供教师查看学生作答并批阅主观题")
    @GetMapping("/submissions/{submissionId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<SubmissionDetailResponse> getSubmission(
            @PathVariable Long submissionId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.getSubmission(
                loginUser.userId(), submissionId, loginUser.role()));
    }

    @Operation(summary = "批阅主观题", description = "给主观题打分；所有主观题都有分数后该份交卷变为已出分")
    @PostMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<SubmissionDetailResponse> gradeSubmission(
            @PathVariable Long submissionId,
            @Valid @RequestBody GradeRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.gradeSubmission(
                loginUser.userId(), submissionId, request, loginUser.role()));
    }

    @Operation(summary = "考试结果分析", description = "平均分、最高最低分、及格率、分数段分布、单题统计")
    @GetMapping("/{examId}/analysis")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ApiResponse<ExamAnalysisResponse> getAnalysis(
            @PathVariable Long examId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.getAnalysis(loginUser.userId(), examId, loginUser.role()));
    }

    // ==================== 学生端 ====================

    @Operation(summary = "我能参加的考试列表", description = "只返回我所在班级关联的考试，带我的交卷状态")
    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<List<StudentExamListItemResponse>> listStudentExams(
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.listStudentExams(loginUser.userId()));
    }

    @Operation(summary = "作答页考试内容", description = "不含答案；只有考试进行中且未交卷时可查看")
    @GetMapping("/student/{examId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<StudentExamDetailResponse> getStudentExam(
            @PathVariable Long examId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.getStudentExam(loginUser.userId(), examId));
    }

    @Operation(summary = "交卷", description = "客观题自动判分，主观题等待教师批阅；同一场考试只能交一次")
    @PostMapping("/student/{examId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<ExamResultResponse> submitExam(
            @PathVariable Long examId,
            @Valid @RequestBody ExamSubmitRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.submitExam(loginUser.userId(), examId, request));
    }

    @Operation(summary = "查看我的成绩", description = "显示我的作答与得分；整份试卷已出分后才显示正确答案和解析")
    @GetMapping("/student/{examId}/result")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<ExamResultResponse> getStudentResult(
            @PathVariable Long examId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(examService.getStudentResult(loginUser.userId(), examId));
    }
}
