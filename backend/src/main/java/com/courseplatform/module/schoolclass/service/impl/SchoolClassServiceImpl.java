package com.courseplatform.module.schoolclass.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.schoolclass.dto.AddStudentRequest;
import com.courseplatform.module.schoolclass.dto.ClassCreateRequest;
import com.courseplatform.module.schoolclass.dto.ClassDetailResponse;
import com.courseplatform.module.schoolclass.dto.ClassListItemResponse;
import com.courseplatform.module.schoolclass.dto.StudentImportFailure;
import com.courseplatform.module.schoolclass.dto.StudentImportItem;
import com.courseplatform.module.schoolclass.dto.StudentImportRequest;
import com.courseplatform.module.schoolclass.dto.StudentImportResponse;
import com.courseplatform.module.schoolclass.dto.StudentImportSuccess;
import com.courseplatform.module.schoolclass.dto.StudentMemberResponse;
import com.courseplatform.module.schoolclass.entity.ClassStudent;
import com.courseplatform.module.schoolclass.entity.SchoolClass;
import com.courseplatform.module.schoolclass.mapper.ClassStudentMapper;
import com.courseplatform.module.schoolclass.mapper.SchoolClassMapper;
import com.courseplatform.module.schoolclass.service.SchoolClassService;
import com.courseplatform.module.user.api.CreatedStudentAccount;
import com.courseplatform.module.user.api.UserAccountFacade;
import com.courseplatform.module.user.api.UserAccountInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 班级与学生管理业务实现（成员 A）。
 *
 * <p>实现班级列表/创建/详情、手动添加/移除学生、逐行批量建立学生账号。
 * 班主任、学生角色及启用状态通过 user 模块的 UserAccountFacade 校验；跨模块不直接访问 user Mapper。
 * 仅非 shell profile 加载。</p>
 */
@Service
@Profile("!shell")
public class SchoolClassServiceImpl implements SchoolClassService {

    private static final Logger log = LoggerFactory.getLogger(SchoolClassServiceImpl.class);
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_TEACHER = "TEACHER";

    private final SchoolClassMapper schoolClassMapper;
    private final ClassStudentMapper classStudentMapper;
    private final UserAccountFacade userAccountFacade;
    private final StudentImportRowService studentImportRowService;

    public SchoolClassServiceImpl(
            SchoolClassMapper schoolClassMapper,
            ClassStudentMapper classStudentMapper,
            UserAccountFacade userAccountFacade,
            StudentImportRowService studentImportRowService
    ) {
        this.schoolClassMapper = schoolClassMapper;
        this.classStudentMapper = classStudentMapper;
        this.userAccountFacade = userAccountFacade;
        this.studentImportRowService = studentImportRowService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassListItemResponse> listClasses(String grade, String major, String keyword) {
        String g = trimToNull(grade);
        String m = trimToNull(major);
        String k = trimToNull(keyword);
        var query = Wrappers.<SchoolClass>lambdaQuery()
                .eq(g != null, SchoolClass::getGrade, g)
                .eq(m != null, SchoolClass::getMajor, m);
        if (k != null) {
            query.and(wrapper -> wrapper
                    .like(SchoolClass::getName, k)
                    .or().like(SchoolClass::getGrade, k)
                    .or().like(SchoolClass::getMajor, k));
        }
        query.orderByAsc(SchoolClass::getGrade)
                .orderByAsc(SchoolClass::getMajor)
                .orderByAsc(SchoolClass::getName)
                .orderByAsc(SchoolClass::getId);
        return schoolClassMapper.selectList(query).stream().map(this::toListItem).toList();
    }

    @Override
    @Transactional
    public ClassDetailResponse createClass(ClassCreateRequest request, Long operatorId, String operatorRole) {
        String grade = request.grade().trim();
        String major = request.major().trim();
        String name = request.name().trim();
        userAccountFacade.requireEnabledTeacher(request.headTeacherId());
        Long duplicate = schoolClassMapper.selectCount(Wrappers.<SchoolClass>lambdaQuery()
                .eq(SchoolClass::getGrade, grade)
                .eq(SchoolClass::getMajor, major)
                .eq(SchoolClass::getName, name));
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "同年级、同专业下已存在同名班级");
        }
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setGrade(grade);
        schoolClass.setMajor(major);
        schoolClass.setName(name);
        schoolClass.setHeadTeacherId(request.headTeacherId());
        schoolClass.setFoundedAt(LocalDateTime.now());
        try {
            schoolClassMapper.insert(schoolClass);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "同年级、同专业下已存在同名班级");
        }
        return getClassDetail(schoolClass.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public ClassDetailResponse getClassDetail(Long classId) {
        SchoolClass schoolClass = requireClass(classId);
        List<ClassStudent> relations = classStudentMapper.findByClassId(classId);
        List<StudentMemberResponse> students = new ArrayList<>();
        for (ClassStudent relation : relations) {
            UserAccountInfo account = userAccountFacade.findUserById(relation.getStudentId());
            if (account == null) {
                continue;
            }
            students.add(new StudentMemberResponse(
                    account.id(), account.username(), account.studentNo(), account.realName(),
                    account.email(), account.phone(), account.status(), relation.getJoinedAt()
            ));
        }
        return new ClassDetailResponse(toListItem(schoolClass), List.copyOf(students));
    }

    @Override
    @Transactional
    public StudentMemberResponse addStudent(Long classId, AddStudentRequest request, Long operatorId, String operatorRole) {
        SchoolClass schoolClass = requireClass(classId);
        requireManagePermission(schoolClass, operatorId, operatorRole);
        UserAccountInfo student = userAccountFacade.requireEnabledStudentByStudentNo(request.studentNo());
        try {
            int inserted = classStudentMapper.insertMembership(classId, student.id());
            if (inserted != 1) {
                throw new IllegalStateException("写入班级成员关系失败");
            }
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "该学生已在本班级中，不能重复添加");
        }
        return new StudentMemberResponse(
                student.id(), student.username(), student.studentNo(), student.realName(),
                student.email(), student.phone(), student.status(), LocalDateTime.now()
        );
    }

    @Override
    @Transactional
    public void removeStudent(Long classId, Long studentId, Long operatorId, String operatorRole) {
        SchoolClass schoolClass = requireClass(classId);
        requireManagePermission(schoolClass, operatorId, operatorRole);
        int deleted = classStudentMapper.deleteMembership(classId, studentId);
        if (deleted == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该学生不在当前班级中");
        }
    }

    @Override
    public StudentImportResponse importStudents(
            Long classId,
            StudentImportRequest request,
            Long operatorId,
            String operatorRole
    ) {
        SchoolClass schoolClass = requireClass(classId);
        requireManagePermission(schoolClass, operatorId, operatorRole);

        List<StudentImportSuccess> successes = new ArrayList<>();
        List<StudentImportFailure> failures = new ArrayList<>();
        for (StudentImportItem item : request.students()) {
            try {
                CreatedStudentAccount created = studentImportRowService.importOne(classId, item);
                successes.add(new StudentImportSuccess(
                        created.studentNo(), created.realName(), created.username(), created.initialPassword()
                ));
            } catch (BusinessException ex) {
                failures.add(new StudentImportFailure(item.studentNo(), item.realName(), ex.getMessage()));
            } catch (DataIntegrityViolationException ex) {
                failures.add(new StudentImportFailure(item.studentNo(), item.realName(), "学号或用户名已存在，或账号写入失败"));
            } catch (RuntimeException ex) {
                // 不记录初始密码或请求中的敏感内容，只记录学号用于排查。
                log.error("Failed to import student account for studentNo={}", item.studentNo(), ex);
                failures.add(new StudentImportFailure(item.studentNo(), item.realName(), "账号创建失败，请稍后重试或联系管理员"));
            }
        }
        return new StudentImportResponse(
                request.students().size(), successes.size(), failures.size(), List.copyOf(successes), List.copyOf(failures)
        );
    }

    private SchoolClass requireClass(Long classId) {
        SchoolClass schoolClass = classId == null ? null : schoolClassMapper.selectById(classId);
        if (schoolClass == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "班级不存在");
        }
        return schoolClass;
    }

    /**
     * 班级名单维护权限：管理员可维护所有班级；教师只能维护自己担任班主任的班级。
     * 普通教师仍可查看班级列表/详情。
     */
    private void requireManagePermission(SchoolClass schoolClass, Long operatorId, String operatorRole) {
        if (ROLE_ADMIN.equals(operatorRole)) {
            return;
        }
        if (ROLE_TEACHER.equals(operatorRole) && Objects.equals(operatorId, schoolClass.getHeadTeacherId())) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "只有管理员或该班班主任可以维护班级学生名单");
    }

    private ClassListItemResponse toListItem(SchoolClass schoolClass) {
        UserAccountInfo teacher = userAccountFacade.findUserById(schoolClass.getHeadTeacherId());
        String teacherName = teacher == null ? "未知教师" : teacher.realName();
        return new ClassListItemResponse(
                schoolClass.getId(), schoolClass.getName(), schoolClass.getGrade(), schoolClass.getMajor(),
                schoolClass.getHeadTeacherId(), teacherName,
                classStudentMapper.countByClassId(schoolClass.getId()), schoolClass.getFoundedAt()
        );
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
