package com.courseplatform.module.schoolclass.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.module.schoolclass.dto.AddStudentRequest;
import com.courseplatform.module.schoolclass.dto.ClassCreateRequest;
import com.courseplatform.module.schoolclass.dto.ClassDetailResponse;
import com.courseplatform.module.schoolclass.dto.ClassListItemResponse;
import com.courseplatform.module.schoolclass.dto.StudentImportRequest;
import com.courseplatform.module.schoolclass.dto.StudentImportResponse;
import com.courseplatform.module.schoolclass.dto.StudentMemberResponse;
import com.courseplatform.module.schoolclass.service.SchoolClassService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 班级与学生管理接口（成员 A）。
 *
 * <p>作用：教师/管理员可查询班级和创建班级；名单维护接口在 Service 中再次校验
 * “管理员或本班班主任”。学生角色无法通过方法级权限调用这些接口。</p>
 */
@Tag(name = "班级与学生管理（A）", description = "班级列表、创建、详情，添加/移除学生，导入名单批量建号")
@RestController
@RequestMapping("/api/classes")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
@Profile("!shell")
public class SchoolClassController {

    private final SchoolClassService schoolClassService;

    public SchoolClassController(SchoolClassService schoolClassService) {
        this.schoolClassService = schoolClassService;
    }

    @Operation(summary = "班级列表", description = "可按年级、专业、关键字过滤；返回按年级/专业/班级排序的平铺列表，前端可分组")
    @GetMapping
    public ApiResponse<List<ClassListItemResponse>> listClasses(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String major,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.success(schoolClassService.listClasses(grade, major, keyword));
    }

    @Operation(summary = "创建班级", description = "教师/管理员可创建；班主任必须为启用中的 TEACHER")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ClassDetailResponse> createClass(
            @Valid @RequestBody ClassCreateRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(schoolClassService.createClass(request, loginUser.userId(), loginUser.role()));
    }

    @Operation(summary = "班级详情与学生名单")
    @GetMapping("/{classId}")
    public ApiResponse<ClassDetailResponse> getClassDetail(@PathVariable Long classId) {
        return ApiResponse.success(schoolClassService.getClassDetail(classId));
    }

    @Operation(summary = "按学号手动添加已有学生", description = "仅管理员或本班班主任可操作；学号必须关联已有启用学生账号")
    @PostMapping("/{classId}/students")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<StudentMemberResponse> addStudent(
            @PathVariable Long classId,
            @Valid @RequestBody AddStudentRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(
                schoolClassService.addStudent(classId, request, loginUser.userId(), loginUser.role())
        );
    }

    @Operation(summary = "从班级移除学生", description = "只删除班级成员关系，不删除学生账号")
    @DeleteMapping("/{classId}/students/{studentId}")
    public ApiResponse<Void> removeStudent(
            @PathVariable Long classId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        schoolClassService.removeStudent(classId, studentId, loginUser.userId(), loginUser.role());
        return ApiResponse.success(null);
    }

    @Operation(summary = "导入名单并批量建立学生账号", description = "最多200行，逐行事务；新建学生默认初始密码为123456，成功行返回该初始密码，失败行返回原因")
    @PostMapping("/{classId}/students/import")
    public ApiResponse<StudentImportResponse> importStudents(
            @PathVariable Long classId,
            @Valid @RequestBody StudentImportRequest request,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        return ApiResponse.success(
                schoolClassService.importStudents(classId, request, loginUser.userId(), loginUser.role())
        );
    }
}
