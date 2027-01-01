package com.courseplatform.module.course.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.course.dto.CourseDetailResponse;
import com.courseplatform.module.course.dto.CourseDraftRequest;
import com.courseplatform.module.course.dto.CourseListItemResponse;
import com.courseplatform.module.course.dto.CourseStatusRequest;
import com.courseplatform.module.course.service.CourseService;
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

/** 课程管理接口（成员 B）：教师管理本人课程，管理员可管理全部课程。 */
@Tag(name = "课程管理（B）")
@RestController
@RequestMapping("/api/courses")
@Profile("!shell")
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @Operation(summary = "课程列表", description = "教师查询自己的课程，管理员查询全部课程；支持按课程名搜索，按创建先后倒序分页。")
    @GetMapping
    public ApiResponse<PageResponse<CourseListItemResponse>> listMyCourses(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(courseService.listMyCourses(
                new PageQuery(page, size), keyword, loginUser.userId(), loginUser.role()));
    }

    @Operation(summary = "课程详情", description = "教师仅可查询自己的课程，管理员可查询全部课程；查不到时返回 404。")
    @GetMapping("/{id}")
    public ApiResponse<CourseDetailResponse> getMyCourse(
            @PathVariable("id") long courseId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(courseService.getMyCourse(courseId, loginUser.userId(), loginUser.role()));
    }

    @Operation(summary = "编辑课程草稿", description = "替换名称、大纲、介绍。班级 ID 数组省略时保留，空数组表示解绑全部班级。")
    @PutMapping("/{id}")
    public ApiResponse<CourseDetailResponse> updateDraft(
            @PathVariable("id") long courseId,
            @Valid @RequestBody CourseDraftRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(courseService.updateDraft(courseId, request, loginUser.userId(), loginUser.role()));
    }

    @Operation(summary = "创建课程草稿", description = "授课教师取当前登录身份。可同时关联已有班级。")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CourseDetailResponse> createDraft(
            @Valid @RequestBody CourseDraftRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(courseService.createDraft(request, loginUser.userId(), loginUser.role()));
    }

    @Operation(summary = "流转课程状态", description = "只支持草稿发布和已发布课程归档；管理员可流转任意课程。")
    @PutMapping("/{id}/status")
    public ApiResponse<CourseListItemResponse> changeStatus(
            @PathVariable("id") long courseId,
            @Valid @RequestBody CourseStatusRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(courseService.changeStatus(courseId, request.status(), loginUser.userId(), loginUser.role()));
    }

    @Operation(summary = "删除课程", description = "教师只能删除自己的课程，管理员可删除任意课程；存在作业或考试关联时拒绝。")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteCourse(
            @PathVariable("id") long courseId, @AuthenticationPrincipal LoginUser loginUser
    ) {
        courseService.deleteCourse(courseId, loginUser.userId(), loginUser.role());
        return ApiResponse.success(null);
    }
}
