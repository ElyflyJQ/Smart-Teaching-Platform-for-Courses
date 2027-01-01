package com.courseplatform.module.course.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.assignment.api.AssignmentQueryFacade;
import com.courseplatform.module.course.dto.CourseClassResponse;
import com.courseplatform.module.course.dto.CourseDetailResponse;
import com.courseplatform.module.course.dto.CourseDraftRequest;
import com.courseplatform.module.course.dto.CourseListItemResponse;
import com.courseplatform.module.course.entity.Course;
import com.courseplatform.module.course.mapper.CourseClassMapper;
import com.courseplatform.module.course.mapper.CourseMapper;
import com.courseplatform.module.schoolclass.entity.SchoolClass;
import com.courseplatform.module.schoolclass.mapper.SchoolClassMapper;
import com.courseplatform.module.user.api.UserAccountFacade;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Profile("!shell")
public class CourseServiceImpl implements CourseService {

    private static final Set<String> STATUSES = Set.of(
            Course.STATUS_DRAFT, Course.STATUS_ACTIVE, Course.STATUS_ARCHIVED);

    private final CourseMapper courseMapper;
    private final CourseClassMapper courseClassMapper;
    // 班级模块当前没有按 ID 批量读取的摘要接口，只读校验所需的班级列。
    private final SchoolClassMapper schoolClassMapper;
    private final UserAccountFacade userAccounts;
    private final CourseHistoryReader historyReader;
    private final AssignmentQueryFacade assignments;

    public CourseServiceImpl(CourseMapper courseMapper, CourseClassMapper courseClassMapper,
                             SchoolClassMapper schoolClassMapper, UserAccountFacade userAccounts,
                             CourseHistoryReader historyReader, AssignmentQueryFacade assignments) {
        this.courseMapper = courseMapper;
        this.courseClassMapper = courseClassMapper;
        this.schoolClassMapper = schoolClassMapper;
        this.userAccounts = userAccounts;
        this.historyReader = historyReader;
        this.assignments = assignments;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseListItemResponse> listMyCourses(
            PageQuery pageQuery, String keyword, Long operatorId, String operatorRole
    ) {
        boolean admin = requireTeacher(operatorId, operatorRole);
        var query = Wrappers.<Course>lambdaQuery()
                .select(Course::getId, Course::getName, Course::getStatus);
        if (!admin) {
            query.eq(Course::getTeacherId, operatorId);
        }
        if (keyword != null && !keyword.isBlank()) {
            String term = keyword.strip();
            if (term.length() > 100) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "课程名关键词不能超过100个字符");
            }
            // 关键词按普通文本做包含匹配，百分号和下划线不是通配符。
            String literal = term.replace("!", "!!").replace("%", "!%").replace("_", "!_");
            query.apply("name LIKE {0} ESCAPE '!'", "%" + literal + "%");
        }
        query.orderByDesc(Course::getId);
        Page<Course> result = courseMapper.selectPage(new Page<>(pageQuery.page(), pageQuery.size()), query);
        var items = result.getRecords().stream()
                .map(course -> new CourseListItemResponse(course.getId(), course.getName(), course.getStatus()))
                .toList();
        return PageResponse.of(items, result.getTotal(), pageQuery.page(), pageQuery.size());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDetailResponse getMyCourse(long courseId, Long operatorId, String operatorRole) {
        boolean admin = requireTeacher(operatorId, operatorRole);
        requireValidCourseId(courseId);
        return toDetail(requireOwnedCourse(courseId, operatorId, admin, false));
    }

    @Override
    @Transactional
    public CourseDetailResponse updateDraft(
            long courseId, CourseDraftRequest request, Long operatorId, String operatorRole
    ) {
        boolean admin = requireTeacher(operatorId, operatorRole);
        requireValidCourseId(courseId);

        Course course = requireOwnedCourse(courseId, operatorId, admin, true);
        if (!Course.STATUS_DRAFT.equals(course.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "只有草稿课程可以编辑");
        }
        // 课程行已加锁，与发布、归档、删除串行；重复保存相同字段也允许成功。
        var update = Wrappers.<Course>lambdaUpdate()
                .set(Course::getName, request.name().strip())
                .set(Course::getOutline, normalizeOptional(request.outline()))
                .set(Course::getIntroHtml, cleanSubmittedIntro(request.introHtml()))
                .eq(Course::getId, courseId);
        if (!admin) {
            update.eq(Course::getTeacherId, operatorId);
        }
        courseMapper.update(null, update);
        // 未传 classIds 保留现有关联，传空数组则解绑全部班级。
        if (request.classIds() != null) {
            replaceClassLinks(courseId, request.classIds());
        }
        return toDetail(requireOwnedCourse(courseId, operatorId, admin, false));
    }

    @Override
    @Transactional
    public CourseDetailResponse createDraft(CourseDraftRequest request, Long operatorId, String operatorRole) {
        requireTeacher(operatorId, operatorRole);

        Course course = Course.draft(request.name().strip(), operatorId, normalizeOptional(request.outline()),
                cleanSubmittedIntro(request.introHtml()));
        if (courseMapper.insert(course) != 1 || course.getId() == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "创建课程草稿失败");
        }
        if (request.classIds() != null && !request.classIds().isEmpty()) {
            insertClassLinks(course.getId(), validatedClassIds(request.classIds()));
        }
        return toDetail(course);
    }

    @Override
    @Transactional
    public CourseListItemResponse changeStatus(long courseId, String targetStatus, Long operatorId, String operatorRole) {
        boolean admin = requireTeacher(operatorId, operatorRole);
        requireValidCourseId(courseId);
        Course course = requireOwnedCourse(courseId, operatorId, admin, true);
        if (targetStatus == null || !STATUSES.contains(targetStatus)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未知课程状态");
        }
        boolean allowed = switch (course.getStatus()) {
            case Course.STATUS_DRAFT -> Course.STATUS_ACTIVE.equals(targetStatus);
            case Course.STATUS_ACTIVE -> Course.STATUS_ARCHIVED.equals(targetStatus);
            default -> false;
        };
        if (!allowed) {
            throw new BusinessException(ErrorCode.CONFLICT, "只允许草稿发布、已发布课程归档，不支持跳过或回退状态");
        }
        var update = Wrappers.<Course>lambdaUpdate()
                .set(Course::getStatus, targetStatus)
                .eq(Course::getId, courseId);
        if (!admin) {
            update.eq(Course::getTeacherId, operatorId);
        }
        courseMapper.update(null, update);
        return new CourseListItemResponse(course.getId(), course.getName(), targetStatus);
    }

    @Override
    @Transactional
    public void deleteCourse(long courseId, Long operatorId, String operatorRole) {
        boolean admin = requireTeacher(operatorId, operatorRole);
        requireValidCourseId(courseId);
        requireOwnedCourse(courseId, operatorId, admin, true);
        if (historyReader.read(courseId).hasReferences()) {
            throw new BusinessException(ErrorCode.CONFLICT, "课程已关联作业或考试，不能删除");
        }
        try {
            // course_class 已配置随课程删除，不修改班级本身。
            var delete = Wrappers.<Course>lambdaQuery().eq(Course::getId, courseId);
            if (!admin) {
                delete.eq(Course::getTeacherId, operatorId);
            }
            courseMapper.delete(delete);
        } catch (DataIntegrityViolationException ex) {
            // 将来接入下游时，数据库也应阻止删除仍被引用的课程。
            throw new BusinessException(ErrorCode.CONFLICT, "课程仍被其他数据引用，不能删除");
        }
    }

    private Course requireOwnedCourse(long courseId, Long operatorId, boolean admin, boolean lockForUpdate) {
        var query = Wrappers.<Course>lambdaQuery()
                .eq(Course::getId, courseId);
        if (!admin) {
            query.eq(Course::getTeacherId, operatorId);
        }
        if (lockForUpdate) {
            query.last("FOR UPDATE");
        }
        Course course = courseMapper.selectOne(query);
        if (course == null) {
            // 无归属的记录与不存在的记录使用同一响应。
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        return course;
    }

    private CourseDetailResponse toDetail(Course course) {
        var teacher = userAccounts.findUserById(course.getTeacherId());
        var classes = loadClasses(courseClassMapper.selectClassIds(course.getId())).stream()
                .map(c -> new CourseClassResponse(c.getId(), c.getName(), c.getGrade(), c.getMajor()))
                .toList();
        var history = historyReader.read(course.getId());
        return new CourseDetailResponse(course.getId(), course.getName(), course.getTeacherId(),
                course.getOutline(), course.getStatus(), teacher == null ? null : teacher.realName(),
                // 读取时也清洗，保护之前已入库的内容。
                CourseIntroHtml.clean(course.getIntroHtml()), classes, history.assignments(), history.exams());
    }

    private List<SchoolClass> loadClasses(List<Long> ids) {
        return ids.isEmpty() ? List.of() : schoolClassMapper.selectList(Wrappers.<SchoolClass>lambdaQuery()
                .select(SchoolClass::getId, SchoolClass::getName, SchoolClass::getGrade, SchoolClass::getMajor)
                .in(SchoolClass::getId, ids)
                .orderByAsc(SchoolClass::getId));
    }

    private List<Long> validatedClassIds(List<Long> requested) {
        var ids = List.copyOf(new LinkedHashSet<>(requested));
        var available = loadClasses(ids);
        if (available.size() != ids.size()) {
            var found = available.stream().map(SchoolClass::getId).toList();
            throw new BusinessException(ErrorCode.BAD_REQUEST, "关联班级不存在，ID：" +
                    ids.stream().filter(id -> !found.contains(id)).toList());
        }
        return ids;
    }

    private void replaceClassLinks(long courseId, List<Long> requested) {
        var ids = validatedClassIds(requested);
        var currentIds = Set.copyOf(courseClassMapper.selectClassIds(courseId));
        var requestedIds = Set.copyOf(ids);
        var removed = currentIds.stream().filter(id -> !requestedIds.contains(id)).sorted().toList();

        // 课程行已加锁，与创建作业及变更作业归属互斥；先校验所有待移除班级，再改关联。
        for (long classId : removed) {
            if (assignments.existsByCourseIdAndClassId(courseId, classId)) {
                throw new BusinessException(ErrorCode.CONFLICT, "班级（ID：" + classId + "）下已有作业，不能解绑");
            }
        }
        if (!removed.isEmpty()) {
            courseClassMapper.deleteLinks(courseId, removed);
        }
        insertClassLinks(courseId, ids.stream().filter(id -> !currentIds.contains(id)).toList());
    }

    private void insertClassLinks(long courseId, List<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        try {
            courseClassMapper.insertLinks(courseId, ids);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "关联班级已发生变化，请刷新班级列表后重试");
        }
    }

    private String cleanSubmittedIntro(String html) {
        String clean = CourseIntroHtml.clean(html);
        if (clean != null && clean.length() > 50_000) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "课程介绍转换为 HTML 后不能超过50000个字符");
        }
        return clean;
    }

    private String normalizeOptional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    private void requireValidCourseId(long courseId) {
        if (courseId < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "课程 ID 必须为正整数");
        }
    }

    private boolean requireTeacher(Long operatorId, String operatorRole) {
        if (operatorId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!"TEACHER".equals(operatorRole) && !"ADMIN".equals(operatorRole)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅教师或管理员可管理课程");
        }
        return "ADMIN".equals(operatorRole);
    }
}
