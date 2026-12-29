package com.courseplatform.module.schoolclass.service;

import com.courseplatform.module.schoolclass.dto.AddStudentRequest;
import com.courseplatform.module.schoolclass.dto.ClassCreateRequest;
import com.courseplatform.module.schoolclass.dto.ClassDetailResponse;
import com.courseplatform.module.schoolclass.dto.ClassListItemResponse;
import com.courseplatform.module.schoolclass.dto.StudentImportRequest;
import com.courseplatform.module.schoolclass.dto.StudentImportResponse;
import com.courseplatform.module.schoolclass.dto.StudentMemberResponse;

import java.util.List;

/**
 * 班级与学生管理业务服务（成员 A）。
 *
 * <p>控制器传入当前登录用户 ID 与角色，由实现类在服务层校验：教师/管理员可查看班级；
 * 只有管理员或该班班主任可以维护名单，避免只依赖前端隐藏按钮。</p>
 */
public interface SchoolClassService {

    /** 班级列表，可按年级、专业过滤；按年级、专业、班级名排序，由前端分组。 */
    List<ClassListItemResponse> listClasses(String grade, String major, String keyword);

    /** 创建班级，校验班主任必须是启用中的教师且班级不重复。 */
    ClassDetailResponse createClass(ClassCreateRequest request, Long operatorId, String operatorRole);

    /** 查看班级基本信息与学生名单。 */
    ClassDetailResponse getClassDetail(Long classId);

    /** 按学号关联已有学生账号并加入班级。 */
    StudentMemberResponse addStudent(Long classId, AddStudentRequest request, Long operatorId, String operatorRole);

    /** 从班级移除学生关系，不删除学生账号。 */
    void removeStudent(Long classId, Long studentId, Long operatorId, String operatorRole);

    /** 逐行批量创建学生账号并加入班级；返回成功与失败明细。 */
    StudentImportResponse importStudents(Long classId, StudentImportRequest request, Long operatorId, String operatorRole);
}
