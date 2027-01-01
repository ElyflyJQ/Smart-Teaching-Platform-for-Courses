package com.courseplatform.module.question.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.question.dto.BatchDeleteRequest;
import com.courseplatform.module.question.dto.BatchDifficultyRequest;
import com.courseplatform.module.question.dto.BatchMoveRequest;
import com.courseplatform.module.question.dto.BatchResultResponse;
import com.courseplatform.module.question.dto.QuestionBankRequest;
import com.courseplatform.module.question.dto.QuestionBankResponse;
import com.courseplatform.module.question.dto.QuestionRequest;
import com.courseplatform.module.question.dto.QuestionResponse;
import com.courseplatform.module.question.dto.QuestionTypeRequest;
import com.courseplatform.module.question.dto.QuestionTypeResponse;
import com.courseplatform.module.question.service.QuestionService;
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
 * 题型和题库管理接口（成员 C）。
 *
 * <p>作用：教师维护自己创建的课程题型、题型下的题库和题库里的题目，管理员可维护全部数据，
 * 支持题目分页筛选与批量删除、批量移动、批量改难度。数据按 created_by 归属教师，
 * Service 对教师再次校验归属；管理员按超级管理员口径跨教师管理。</p>
 */
@Tag(name = "题型和题库管理（C）", description = "课程题型、题库、题目录入编辑及批量操作")
@RestController
@RequestMapping("/api/questions")
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
@Profile("!shell")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @Operation(summary = "可用课程名称列表", description = "从课程模块读取：教师返回本人负责的课程名称，管理员返回全部课程名称，供题型筛选和新建题型使用")
    @GetMapping("/courses")
    public ApiResponse<List<String>> listCourses(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(questionService.listCourses(loginUser.userId(), loginUser.role()));
    }

    @Operation(summary = "题型列表", description = "可按课程、关键词过滤；返回题库数与题目数")
    @GetMapping("/types")
    public ApiResponse<List<QuestionTypeResponse>> listTypes(
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.listTypes(
                loginUser.userId(), courseName, keyword, loginUser.role()));
    }

    @Operation(summary = "新建题型", description = "同教师同课程下题型名称不能重复")
    @PostMapping("/types")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<QuestionTypeResponse> createType(
            @Valid @RequestBody QuestionTypeRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.createType(loginUser.userId(), request, loginUser.role()));
    }

    @Operation(summary = "编辑题型", description = "题型下已有题库时不能修改作答方式")
    @PutMapping("/types/{typeId}")
    public ApiResponse<QuestionTypeResponse> updateType(
            @PathVariable Long typeId,
            @Valid @RequestBody QuestionTypeRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.updateType(
                loginUser.userId(), typeId, request, loginUser.role()));
    }

    @Operation(summary = "删除题型", description = "题型下还有题库时不能删除")
    @DeleteMapping("/types/{typeId}")
    public ApiResponse<Void> deleteType(
            @PathVariable Long typeId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        questionService.deleteType(loginUser.userId(), typeId, loginUser.role());
        return ApiResponse.success(null);
    }

    @Operation(summary = "题型下属题库列表", description = "返回题库及题目数量")
    @GetMapping("/types/{typeId}/banks")
    public ApiResponse<List<QuestionBankResponse>> listBanks(
            @PathVariable Long typeId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.listBanks(loginUser.userId(), typeId, loginUser.role()));
    }

    @Operation(summary = "在题型下新建题库", description = "同题型下题库名称不能重复")
    @PostMapping("/types/{typeId}/banks")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<QuestionBankResponse> createBank(
            @PathVariable Long typeId,
            @Valid @RequestBody QuestionBankRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.createBank(
                loginUser.userId(), typeId, request, loginUser.role()));
    }

    @Operation(summary = "当前账号可见的全部题库", description = "可按课程过滤，供批量移动题目和考试组卷使用")
    @GetMapping("/banks/options")
    public ApiResponse<List<QuestionBankResponse>> listBankOptions(
            @RequestParam(required = false) String courseName,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.listBankOptions(
                loginUser.userId(), courseName, loginUser.role()));
    }

    @Operation(summary = "编辑题库")
    @PutMapping("/banks/{bankId}")
    public ApiResponse<QuestionBankResponse> updateBank(
            @PathVariable Long bankId,
            @Valid @RequestBody QuestionBankRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.updateBank(
                loginUser.userId(), bankId, request, loginUser.role()));
    }

    @Operation(summary = "删除题库", description = "题库下还有题目时不能删除")
    @DeleteMapping("/banks/{bankId}")
    public ApiResponse<Void> deleteBank(
            @PathVariable Long bankId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        questionService.deleteBank(loginUser.userId(), bankId, loginUser.role());
        return ApiResponse.success(null);
    }

    @Operation(summary = "题目分页列表", description = "可按题库、难度、题干关键词过滤")
    @GetMapping
    public ApiResponse<PageResponse<QuestionResponse>> listQuestions(
            @RequestParam(required = false) Long bankId,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        PageQuery pageQuery = new PageQuery(page, size);
        return ApiResponse.success(questionService.listQuestions(
                loginUser.userId(), bankId, difficulty, keyword, pageQuery.page(), pageQuery.size(),
                loginUser.role()));
    }

    @Operation(summary = "题目详情", description = "含选项、答案与解析")
    @GetMapping("/{questionId}")
    public ApiResponse<QuestionResponse> getQuestion(
            @PathVariable Long questionId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.getQuestion(loginUser.userId(), questionId, loginUser.role()));
    }

    @Operation(summary = "新建题目", description = "选项与答案按题型作答方式校验并规范化")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<QuestionResponse> createQuestion(
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.createQuestion(loginUser.userId(), request, loginUser.role()));
    }

    @Operation(summary = "编辑题目")
    @PutMapping("/{questionId}")
    public ApiResponse<QuestionResponse> updateQuestion(
            @PathVariable Long questionId,
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.updateQuestion(
                loginUser.userId(), questionId, request, loginUser.role()));
    }

    @Operation(summary = "删除题目", description = "已被考试引用时不能删除")
    @DeleteMapping("/{questionId}")
    public ApiResponse<Void> deleteQuestion(
            @PathVariable Long questionId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        questionService.deleteQuestion(loginUser.userId(), questionId, loginUser.role());
        return ApiResponse.success(null);
    }

    @Operation(summary = "批量删除题目", description = "全有或全无，任一题目已被考试引用时整体失败")
    @PostMapping("/batch/delete")
    public ApiResponse<BatchResultResponse> batchDelete(
            @Valid @RequestBody BatchDeleteRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.batchDelete(loginUser.userId(), request, loginUser.role()));
    }

    @Operation(summary = "批量移动题目", description = "只能移动到本人名下且作答方式相同的题库")
    @PostMapping("/batch/move")
    public ApiResponse<BatchResultResponse> batchMove(
            @Valid @RequestBody BatchMoveRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.batchMove(loginUser.userId(), request, loginUser.role()));
    }

    @Operation(summary = "批量修改题目难度")
    @PostMapping("/batch/difficulty")
    public ApiResponse<BatchResultResponse> batchDifficulty(
            @Valid @RequestBody BatchDifficultyRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(questionService.batchDifficulty(
                loginUser.userId(), request, loginUser.role()));
    }
}
