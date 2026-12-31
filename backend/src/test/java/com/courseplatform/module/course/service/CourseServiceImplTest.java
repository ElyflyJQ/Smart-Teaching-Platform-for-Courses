package com.courseplatform.module.course.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.assignment.api.AssignmentBrief;
import com.courseplatform.module.assignment.api.AssignmentQueryFacade;
import com.courseplatform.module.course.dto.CourseDraftRequest;
import com.courseplatform.module.course.dto.CourseHistoryItem;
import com.courseplatform.module.course.entity.Course;
import com.courseplatform.module.course.mapper.CourseClassMapper;
import com.courseplatform.module.course.mapper.CourseMapper;
import com.courseplatform.module.schoolclass.entity.SchoolClass;
import com.courseplatform.module.schoolclass.mapper.SchoolClassMapper;
import com.courseplatform.module.user.api.UserAccountFacade;
import com.courseplatform.module.user.api.UserAccountInfo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseServiceImplTest {

    private final AtomicReference<Course> inserted = new AtomicReference<>();
    private final AtomicReference<Page<?>> requestedPage = new AtomicReference<>();
    private final AtomicReference<LambdaQueryWrapper<?>> listQuery = new AtomicReference<>();
    private final AtomicReference<LambdaQueryWrapper<?>> detailQuery = new AtomicReference<>();
    private final AtomicReference<LambdaQueryWrapper<?>> deleteQuery = new AtomicReference<>();
    private final AtomicReference<LambdaUpdateWrapper<?>> updateQuery = new AtomicReference<>();
    private Course selectedCourse;
    private List<Long> classLinks = List.of();
    private int linkDeletes;
    private final List<Long> deletedClassIds = new ArrayList<>();
    private final List<Long> insertedClassIds = new ArrayList<>();
    private final List<Long> assignmentChecks = new ArrayList<>();
    private List<Long> classesWithAssignments = List.of();
    private List<AssignmentBrief> courseAssignments = List.of();
    private List<SchoolClass> availableClasses = List.of();
    private CourseHistoryReader.History history = new CourseHistoryReader.History(List.of(), List.of());
    private int updatedRows;
    private final CourseMapper mapper = (CourseMapper) Proxy.newProxyInstance(
            CourseMapper.class.getClassLoader(), new Class<?>[]{CourseMapper.class}, (proxy, method, args) -> {
                if ("selectPage".equals(method.getName())) {
                    Page<?> page = (Page<?>) args[0];
                    requestedPage.set(page);
                    listQuery.set((LambdaQueryWrapper<?>) args[1]);
                    Course result = Course.draft("软件工程", 42L, "列表不显示大纲", null);
                    result.setId(101L);
                    return new Page<Course>(page.getCurrent(), page.getSize(), 5).setRecords(List.of(result));
                }
                if ("selectOne".equals(method.getName())) {
                    detailQuery.set((LambdaQueryWrapper<?>) args[0]);
                    return selectedCourse;
                }
                if ("update".equals(method.getName())) {
                    updateQuery.set((LambdaUpdateWrapper<?>) args[1]);
                    return updatedRows;
                }
                if ("delete".equals(method.getName())) {
                    deleteQuery.set((LambdaQueryWrapper<?>) args[0]);
                    return 1;
                }
                if (!"insert".equals(method.getName())) {
                    throw new AssertionError("Unexpected mapper call: " + method.getName());
                }
                Course course = (Course) args[0];
                inserted.set(course);
                course.setId(101L);
                return 1;
            });
    private final CourseClassMapper links = new CourseClassMapper() {
        @Override
        public List<Long> selectClassIds(long courseId) {
            return classLinks;
        }

        @Override
        public int deleteLinks(long courseId, List<Long> classIds) {
            int previousSize = classLinks.size();
            classLinks = classLinks.stream().filter(id -> !classIds.contains(id)).toList();
            deletedClassIds.addAll(classIds);
            linkDeletes++;
            return previousSize - classLinks.size();
        }

        @Override
        public int insertLinks(long courseId, List<Long> classIds) {
            var combined = new ArrayList<>(classLinks);
            combined.addAll(classIds);
            classLinks = List.copyOf(combined);
            insertedClassIds.addAll(classIds);
            return classIds.size();
        }
    };
    private final SchoolClassMapper classes = (SchoolClassMapper) Proxy.newProxyInstance(
            SchoolClassMapper.class.getClassLoader(), new Class<?>[]{SchoolClassMapper.class}, (proxy, method, args) -> {
                if (!"selectList".equals(method.getName())) {
                    throw new AssertionError("Unexpected class mapper call: " + method.getName());
                }
                var query = (LambdaQueryWrapper<?>) args[0];
                query.getSqlSegment();
                return availableClasses.stream()
                        .filter(item -> query.getParamNameValuePairs().containsValue(item.getId()))
                        .toList();
            });
    private final UserAccountFacade users = (UserAccountFacade) Proxy.newProxyInstance(
            UserAccountFacade.class.getClassLoader(), new Class<?>[]{UserAccountFacade.class}, (proxy, method, args) -> {
                if (!"findUserById".equals(method.getName())) {
                    throw new AssertionError("Unexpected account facade call: " + method.getName());
                }
                return new UserAccountInfo((Long) args[0], "teacher", "TEACHER", "张老师", null, null, null, 1);
            });
    private final AssignmentQueryFacade assignments = new AssignmentQueryFacade() {
        @Override
        public List<AssignmentBrief> findByCourseId(long courseId) {
            assertEquals(101L, courseId);
            return courseAssignments;
        }

        @Override
        public boolean existsByCourseIdAndClassId(long courseId, long classId) {
            assertEquals(101L, courseId);
            assignmentChecks.add(classId);
            return classesWithAssignments.contains(classId);
        }
    };
    private final CourseService service = new CourseServiceImpl(mapper, links, classes, users, id -> history, assignments);

    @BeforeAll
    static void initializeMapperMetadata() {
        // 该测试不启动数据库，手动注册 lambda 列引用使用的实体元数据。
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "course-test"),
                Course.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "class-read-test"),
                SchoolClass.class);
    }

    @Test
    void teacherCreatesDraftOwnedByCurrentAccount() {
        availableClasses = List.of(schoolClass(9L, "计科 1 班"));
        var response = service.createDraft(new CourseDraftRequest("  软件工程  ", "  第一章\n第二章  ",
                        "<p class='old'><strong>介绍</strong><script>忽略</script></p>", List.of(9L, 9L)),
                42L, "TEACHER");

        assertEquals(101L, response.id());
        assertEquals(42L, inserted.get().getTeacherId());
        assertEquals(42L, response.teacherId());
        assertEquals("软件工程", response.name());
        assertEquals("第一章\n第二章", response.outline());
        assertEquals("<p><strong>介绍</strong></p>", inserted.get().getIntroHtml());
        assertEquals(inserted.get().getIntroHtml(), response.introHtml());
        assertEquals("张老师", response.teacherName());
        assertEquals(List.of(9L), classLinks);
        assertEquals("计科 1 班", response.classes().get(0).name());
        assertTrue(response.assignmentHistory().isEmpty());
        assertTrue(response.examHistory().isEmpty());
        assertEquals("DRAFT", inserted.get().getStatus());
        assertEquals("DRAFT", response.status());
    }

    @Test
    void studentCannotCreateDraft() {
        var request = new CourseDraftRequest("软件工程", null, null, null);
        var error = assertThrows(BusinessException.class, () -> service.createDraft(request, 55L, "STUDENT"));

        assertEquals(ErrorCode.FORBIDDEN, error.getErrorCode());
        assertNull(inserted.get());
    }

    @Test
    void teacherListReturnsSummariesAndPageMetadata() {
        var result = service.listMyCourses(new PageQuery(2, 2), "软件", 42L, "TEACHER");

        var query = listQuery.get();
        String sql = query.getSqlSegment();
        assertTrue(sql.contains("teacher_id ="));
        assertTrue(sql.contains("name LIKE"));
        assertTrue(query.getParamNameValuePairs().containsValue(42L));
        assertTrue(query.getParamNameValuePairs().containsValue("%软件%"));
        assertEquals(2L, requestedPage.get().getCurrent());
        assertEquals(2L, requestedPage.get().getSize());
        assertEquals(2L, result.page());
        assertEquals(2L, result.size());
        assertEquals(5L, result.total());
        assertEquals(1, result.items().size());
        assertEquals(101L, result.items().get(0).id());
        assertEquals("软件工程", result.items().get(0).name());
        assertEquals("DRAFT", result.items().get(0).status());
    }

    @Test
    void studentCannotQueryTeacherCourses() {
        var error = assertThrows(BusinessException.class,
                () -> service.listMyCourses(PageQuery.defaults(), null, 55L, "STUDENT"));

        assertEquals(ErrorCode.FORBIDDEN, error.getErrorCode());
        assertNull(requestedPage.get());
    }

    @Test
    void teacherDetailUsesBothCourseIdAndTeacherId() {
        selectedCourse = Course.draft("软件工程", 42L, "第一章", "<p style='color:red'>介绍</p>");
        selectedCourse.setId(101L);

        var result = service.getMyCourse(101L, 42L, "TEACHER");

        var query = detailQuery.get();
        String sql = query.getSqlSegment();
        assertTrue(sql.contains("id =") && sql.contains("teacher_id ="));
        assertTrue(query.getParamNameValuePairs().containsValue(101L));
        assertTrue(query.getParamNameValuePairs().containsValue(42L));
        assertEquals(101L, result.id());
        assertEquals("软件工程", result.name());
        assertEquals(42L, result.teacherId());
        assertEquals("第一章", result.outline());
        assertEquals("<p>介绍</p>", result.introHtml());
        assertEquals("张老师", result.teacherName());
        assertEquals("DRAFT", result.status());
    }

    @Test
    void teacherDetailReturnsNotFoundWhenNoOwnedCourseMatches() {
        var error = assertThrows(BusinessException.class, () -> service.getMyCourse(101L, 77L, "TEACHER"));

        assertEquals(ErrorCode.NOT_FOUND, error.getErrorCode());
    }

    @Test
    void invalidCourseIdDoesNotQueryDatabase() {
        var error = assertThrows(BusinessException.class, () -> service.getMyCourse(0L, 42L, "TEACHER"));

        assertEquals(ErrorCode.BAD_REQUEST, error.getErrorCode());
        assertNull(detailQuery.get());
    }

    @Test
    void updateLocksOwnedDraftAndWritesOnlyEditableFields() {
        selectCourse(Course.STATUS_DRAFT);
        updatedRows = 1;

        service.updateDraft(101L, new CourseDraftRequest("  新课程名  ", " ", "<p>介绍</p>", null), 42L, "TEACHER");

        var query = updateQuery.get();
        String set = query.getSqlSet();
        String conditions = query.getSqlSegment();
        assertTrue(set.contains("name=") && set.contains("outline=") && set.contains("intro_html="));
        assertEquals(3, set.split(",").length);
        assertTrue(conditions.contains("(id =") && conditions.contains("teacher_id ="));
        assertTrue(query.getParamNameValuePairs().values().containsAll(List.of(101L, 42L, "新课程名", "<p>介绍</p>")));
        assertTrue(query.getParamNameValuePairs().containsValue(null));
    }

    @Test
    void updateReturnsNotFoundWhenTeacherDoesNotOwnCourse() {
        var error = assertThrows(BusinessException.class,
                () -> service.updateDraft(101L, new CourseDraftRequest("新课程名", null, null, List.of(9L)), 77L, "TEACHER"));

        assertEquals(ErrorCode.NOT_FOUND, error.getErrorCode());
        assertTrue(assignmentChecks.isEmpty());
        assertEquals(0, linkDeletes);
    }

    @Test
    void unchangedDraftIsSuccessfulWhenDatabaseReportsZeroChanges() {
        selectCourse(Course.STATUS_DRAFT);

        var result = service.updateDraft(101L, new CourseDraftRequest("软件工程", null, null, null), 42L, "TEACHER");

        assertEquals(101L, result.id());
        assertEquals("软件工程", result.name());
    }

    @Test
    void studentCannotAttemptDraftUpdate() {
        var error = assertThrows(BusinessException.class,
                () -> service.updateDraft(101L, new CourseDraftRequest("新课程名", null, null, List.of(9L)), 55L, "STUDENT"));

        assertEquals(ErrorCode.FORBIDDEN, error.getErrorCode());
        assertNull(updateQuery.get());
        assertTrue(assignmentChecks.isEmpty());
        assertEquals(0, linkDeletes);
    }

    @Test
    void rejectsMissingClassBeforeReplacingExistingLinks() {
        selectCourse(Course.STATUS_DRAFT);
        classLinks = List.of(9L);

        var error = assertThrows(BusinessException.class, () -> service.updateDraft(
                101, new CourseDraftRequest("软件工程", null, null, List.of(999L)), 42L, "TEACHER"));

        assertEquals(ErrorCode.BAD_REQUEST, error.getErrorCode());
        assertTrue(error.getMessage().contains("999"));
        assertEquals(0, linkDeletes);
        assertEquals(List.of(9L), classLinks);
        assertTrue(assignmentChecks.isEmpty());
    }

    @Test
    void cannotUnbindAnyClassesWhenOneRemovedClassHasAssignments() {
        selectCourse(Course.STATUS_DRAFT);
        classLinks = List.of(9L, 10L);
        classesWithAssignments = List.of(10L);
        availableClasses = List.of(schoolClass(11L, "计科 3 班"));

        // 即使第一个待移除班级没有作业，后续发现冲突也不能先删除它或新增其他关联。
        var error = assertThrows(BusinessException.class, () -> service.updateDraft(
                101L, new CourseDraftRequest("软件工程", null, null, List.of(11L)), 42L, "TEACHER"));

        assertEquals(ErrorCode.CONFLICT, error.getErrorCode());
        assertTrue(error.getMessage().contains("ID：10") && error.getMessage().contains("已有作业，不能解绑"));
        assertEquals(List.of(9L, 10L), assignmentChecks);
        assertEquals(List.of(9L, 10L), classLinks);
        assertEquals(0, linkDeletes);
        assertTrue(insertedClassIds.isEmpty());
    }

    @Test
    void unbindsOnlyRemovedClassWithoutAssignments() {
        selectCourse(Course.STATUS_DRAFT);
        classLinks = List.of(9L, 10L);
        classesWithAssignments = List.of(9L);
        availableClasses = List.of(schoolClass(9L, "计科 1 班"));

        var detail = service.updateDraft(101L,
                new CourseDraftRequest("软件工程", null, null, List.of(9L)), 42L, "TEACHER");

        assertEquals(List.of(10L), assignmentChecks);
        assertEquals(List.of(10L), deletedClassIds);
        assertTrue(insertedClassIds.isEmpty());
        assertEquals(9L, detail.classes().get(0).id());
    }

    @Test
    void addingClassDoesNotCheckOrRewriteRetainedClassWithAssignments() {
        selectCourse(Course.STATUS_DRAFT);
        classLinks = List.of(9L);
        classesWithAssignments = List.of(9L);
        availableClasses = List.of(schoolClass(9L, "计科 1 班"), schoolClass(10L, "计科 2 班"));

        service.updateDraft(101L, new CourseDraftRequest("软件工程", null, null, List.of(9L, 10L)), 42L, "TEACHER");

        assertTrue(assignmentChecks.isEmpty());
        assertEquals(0, linkDeletes);
        assertEquals(List.of(10L), insertedClassIds);
        assertEquals(List.of(9L, 10L), classLinks);
    }

    @Test
    void omittedClassIdsPreserveLinksButEmptyListRemovesThem() {
        selectCourse(Course.STATUS_DRAFT);
        classLinks = List.of(9L);
        availableClasses = List.of(schoolClass(9L, "计科 1 班"));

        var preserved = service.updateDraft(101,
                new CourseDraftRequest("软件工程", null, null, null), 42L, "TEACHER");
        assertEquals(1, preserved.classes().size());
        assertEquals(0, linkDeletes);

        var cleared = service.updateDraft(101,
                new CourseDraftRequest("软件工程", null, null, List.of()), 42L, "TEACHER");
        assertTrue(cleared.classes().isEmpty());
        assertEquals(1, linkDeletes);
    }

    @Test
    void rejectsEditingPublishedCourseBeforeWriting() {
        selectCourse(Course.STATUS_ACTIVE);
        var error = assertThrows(BusinessException.class, () -> service.updateDraft(
                101, new CourseDraftRequest("软件工程", null, null, List.of()), 42L, "TEACHER"));

        assertEquals(ErrorCode.CONFLICT, error.getErrorCode());
        assertNull(updateQuery.get());
        assertEquals(0, linkDeletes);
    }

    @Test
    void draftPublishesAndActiveArchivesUsingOwnedRowLock() {
        selectCourse(Course.STATUS_DRAFT);
        assertEquals("ACTIVE", service.changeStatus(101, "ACTIVE", 42L, "TEACHER").status());
        var lock = detailQuery.get();
        assertTrue(lock.getSqlSegment().endsWith("FOR UPDATE"));
        assertTrue(lock.getParamNameValuePairs().values().containsAll(List.of(101L, 42L)));
        assertTrue(updateQuery.get().getSqlSet().startsWith("status="));

        selectCourse(Course.STATUS_ACTIVE);
        assertEquals("ARCHIVED", service.changeStatus(101, "ARCHIVED", 42L, "TEACHER").status());
    }

    @Test
    void rejectsUnknownStatusAndAllNonforwardTransitions() {
        for (String from : List.of("DRAFT", "ACTIVE", "ARCHIVED")) {
            selectCourse(from);
            for (String to : List.of("DRAFT", "ACTIVE", "ARCHIVED", "UNKNOWN")) {
                if (from.equals("DRAFT") && to.equals("ACTIVE") || from.equals("ACTIVE") && to.equals("ARCHIVED")) {
                    continue;
                }
                var error = assertThrows(BusinessException.class,
                        () -> service.changeStatus(101, to, 42L, "TEACHER"));
                assertEquals(to.equals("UNKNOWN") ? ErrorCode.BAD_REQUEST : ErrorCode.CONFLICT, error.getErrorCode());
            }
        }
        assertNull(updateQuery.get());
    }

    @Test
    void detailAndDeleteProtectionUseSameAssignmentFacade() {
        selectCourse(Course.STATUS_ACTIVE);
        var deadline = LocalDateTime.of(2027, 1, 10, 18, 0);
        courseAssignments = List.of(new AssignmentBrief(8L, "第二次作业", deadline),
                new AssignmentBrief(6L, "第一次作业", deadline.minusDays(1)));
        var reader = new AssignmentCourseHistoryReader(assignments);
        var serviceWithAssignments = new CourseServiceImpl(mapper, links, classes, users, reader, assignments);

        var detail = serviceWithAssignments.getMyCourse(101L, 42L, "TEACHER");
        assertEquals(List.of(new CourseHistoryItem(8L, "第二次作业"),
                new CourseHistoryItem(6L, "第一次作业")), detail.assignmentHistory());
        assertTrue(detail.examHistory().isEmpty());

        // 有作业引用时应先报业务冲突，不尝试删除课程行。
        var error = assertThrows(BusinessException.class,
                () -> serviceWithAssignments.deleteCourse(101L, 42L, "TEACHER"));
        assertEquals(ErrorCode.CONFLICT, error.getErrorCode());
        assertTrue(error.getMessage().contains("作业或考试"));
        assertNull(deleteQuery.get());
    }

    @Test
    void emptyAssignmentFacadeReturnsEmptyHistoriesAndAllowsDelete() {
        selectCourse(Course.STATUS_DRAFT);
        var reader = new AssignmentCourseHistoryReader(assignments);
        var serviceWithAssignments = new CourseServiceImpl(mapper, links, classes, users, reader, assignments);

        var detail = serviceWithAssignments.getMyCourse(101L, 42L, "TEACHER");
        assertTrue(detail.assignmentHistory().isEmpty());
        assertTrue(detail.examHistory().isEmpty());
        serviceWithAssignments.deleteCourse(101L, 42L, "TEACHER");
        assertTrue(deleteQuery.get().getSqlSegment().contains("teacher_id ="));
    }

    @Test
    void cannotDeleteCourseWithEitherKindOfHistory() {
        selectCourse(Course.STATUS_ARCHIVED);
        var item = new CourseHistoryItem(1L, "下游记录");
        for (var found : List.of(new CourseHistoryReader.History(List.of(item), List.of()),
                new CourseHistoryReader.History(List.of(), List.of(item)))) {
            history = found;
            var error = assertThrows(BusinessException.class, () -> service.deleteCourse(101, 42L, "TEACHER"));
            assertEquals(ErrorCode.CONFLICT, error.getErrorCode());
            assertTrue(error.getMessage().contains("作业或考试"));
        }
        assertNull(deleteQuery.get());
    }

    @Test
    void deletesOwnedUnreferencedCourseAndLeavesClassCascadeToDatabase() {
        selectCourse(Course.STATUS_ARCHIVED);
        service.deleteCourse(101, 42L, "TEACHER");
        var query = deleteQuery.get();
        assertTrue(query.getSqlSegment().contains("teacher_id ="));
        assertTrue(query.getParamNameValuePairs().values().containsAll(List.of(101L, 42L)));
        assertEquals(0, linkDeletes);
    }

    @Test
    void otherTeacherCannotDeleteOrChangeStatus() {
        assertEquals(ErrorCode.NOT_FOUND, assertThrows(BusinessException.class,
                () -> service.deleteCourse(101, 77L, "TEACHER")).getErrorCode());
        assertEquals(ErrorCode.NOT_FOUND, assertThrows(BusinessException.class,
                () -> service.changeStatus(101, "ACTIVE", 77L, "TEACHER")).getErrorCode());
        assertNull(deleteQuery.get());
        assertNull(updateQuery.get());
    }

    private void selectCourse(String status) {
        selectedCourse = Course.draft("软件工程", 42L, null, null);
        selectedCourse.setId(101L);
        ReflectionTestUtils.setField(selectedCourse, "status", status);
    }

    private static SchoolClass schoolClass(long id, String name) {
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setId(id);
        schoolClass.setName(name);
        schoolClass.setGrade("2024级");
        schoolClass.setMajor("软件工程");
        return schoolClass;
    }
}
