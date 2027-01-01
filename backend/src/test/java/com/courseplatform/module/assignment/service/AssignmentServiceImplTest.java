package com.courseplatform.module.assignment.service;

import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.assignment.dto.AssignmentGradeRequest;
import com.courseplatform.module.assignment.dto.AssignmentSaveRequest;
import com.courseplatform.module.assignment.dto.AssignmentSubmitRequest;
import com.courseplatform.module.assignment.entity.Assignment;
import com.courseplatform.module.assignment.entity.AssignmentSubmission;
import com.courseplatform.module.assignment.enums.AssignmentStatus;
import com.courseplatform.module.assignment.enums.AssignmentSubmissionStatus;
import com.courseplatform.module.assignment.mapper.AssignmentMapper;
import com.courseplatform.module.assignment.mapper.AssignmentScopeMapper;
import com.courseplatform.module.assignment.mapper.AssignmentSubmissionMapper;
import com.courseplatform.module.assignment.mapper.AssignmentSummaryRow;
import com.courseplatform.security.LoginUser;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;

class AssignmentServiceImplTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 31, 12, 0);
    private static final LoginUser TEACHER = new LoginUser(7L, "teacher_a", "TEACHER");
    private static final LoginUser OTHER = new LoginUser(8L, "teacher_b", "TEACHER");
    private static final LoginUser STUDENT = new LoginUser(21L, "student_a", "STUDENT");
    private static final LoginUser OUTSIDE = new LoginUser(22L, "outside", "STUDENT");
    private static final LoginUser ADMIN = new LoginUser(1L, "admin", "ADMIN");

    private Assignment assignment = sample(NOW.minusHours(1), NOW.plusHours(1));
    private final Map<Long, AssignmentSubmission> attempts = new HashMap<>();
    private int definitionsWritten;
    private int gradesWritten;

    // 与课程单测一样用 JDK 代理替代 Mapper，数据库 SQL 另用真实 MySQL 联调。
    private final AssignmentMapper assignments = fake(AssignmentMapper.class, (method, args) -> switch (method) {
        case "lockById", "selectById" -> (long) args[0] == 101L ? assignment : null;
        case "insert", "updateDefinition" -> {
            var saved = (Assignment) args[0];
            saved.setId(101L);
            definitionsWritten++;
            assignment = saved;
            yield 1;
        }
        case "selectSummary" -> row((Long) args[1]);
        case "countVisible" -> 1L;
        case "selectVisible" -> List.of(row(STUDENT.userId()));
        default -> throw new AssertionError(method);
    });
    private final AssignmentScopeMapper scopes = fake(AssignmentScopeMapper.class, (method, args) -> switch (method) {
        case "findCourseOwner", "lockCourseOwner" -> (long) args[0] == 11L ? TEACHER.userId() : null;
        case "classExists" -> (long) args[0] == 31L || (long) args[0] == 32L;
        case "lockCourseClass" -> (long) args[1] == 31L ? 31L : null;
        case "studentCanAccess" -> STUDENT.userId().equals(args[2]);
        default -> throw new AssertionError(method);
    });
    private final AssignmentSubmissionMapper submissions = fake(AssignmentSubmissionMapper.class, (method, args) ->
        switch (method) {
            case "find" -> attempts.get((Long) args[1]);
            case "hasAny" -> !attempts.isEmpty();
            case "upsertLatest" -> {
                long studentId = (long) args[1];
                var saved = new AssignmentSubmission();
                ReflectionTestUtils.setField(saved, "id", 55L);
                ReflectionTestUtils.setField(saved, "content", args[2]);
                ReflectionTestUtils.setField(saved, "submittedAt", args[3]);
                attempts.put(studentId, saved);
                yield 1;
            }
            case "stampGrade" -> {
                var saved = attempts.get((Long) args[1]);
                ReflectionTestUtils.setField(saved, "score", args[2]);
                ReflectionTestUtils.setField(saved, "comment", args[3]);
                ReflectionTestUtils.setField(saved, "gradedBy", args[4]);
                ReflectionTestUtils.setField(saved, "gradedAt", args[5]);
                gradesWritten++;
                yield 1;
            }
            default -> throw new AssertionError(method);
        }
    );
    private final AssignmentService service = serviceAt(NOW);

    @Test
    void rejectsOtherTeachersAndStudentsOutsideTheCourseClass() {
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.detail(101, OTHER)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.roster(101, PageQuery.defaults(), OTHER)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.update(101, valid(11, 31), OTHER)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.detail(101, OUTSIDE)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.submit(101, new AssignmentSubmitRequest("文本"), OUTSIDE)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.grade(101, 21, grade("60"), STUDENT)).getErrorCode());
        assertTrue(attempts.isEmpty());
    }

    @Test
    void adminCanManageAnyTeachersAssignmentAndCreationKeepsCourseOwner() {
        assertEquals("作业", service.detail(101, ADMIN).assignment().title());
        service.submit(101, new AssignmentSubmitRequest("正文"), STUDENT);
        var graded = service.grade(101, 21, grade("80"), ADMIN);

        assertEquals(80, graded.score());
        assertEquals(ADMIN.userId(), graded.gradedBy());
        assertEquals(1, gradesWritten);
        var created = service.create(valid(11, 31), ADMIN);
        assertEquals("作业", created.assignment().title());
        assertEquals(TEACHER.userId(), assignment.getCreatedBy());
        assertEquals(1, definitionsWritten);
    }

    @Test
    void rejectsEqualOrInvertedTimeRangesWithoutWriting() {
        for (var deadline : List.of(NOW, NOW.minusSeconds(1))) {
            var error = assertThrows(BusinessException.class, () -> service.create(
                    new AssignmentSaveRequest(11L, 31L, "作业", "要求", NOW, deadline), TEACHER));
            assertEquals(ErrorCode.BAD_REQUEST, error.getErrorCode());
            assertTrue(error.getMessage().contains("截止时间"));
        }
        assertEquals(0, definitionsWritten);
    }

    @Test
    void missingCourseOrClassAndUnlinkedClassAreRejectedBeforeWrites() {
        assertEquals(ErrorCode.NOT_FOUND, assertThrows(BusinessException.class,
                () -> service.create(valid(19, 31), TEACHER)).getErrorCode());
        assertEquals(ErrorCode.NOT_FOUND, assertThrows(BusinessException.class,
                () -> service.create(valid(11, 39), TEACHER)).getErrorCode());
        assertEquals(ErrorCode.BAD_REQUEST, assertThrows(BusinessException.class,
                () -> service.create(valid(11, 32), TEACHER)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.create(valid(11, 31), OTHER)).getErrorCode());
        assertEquals(0, definitionsWritten);
    }

    @Test
    void cannotGradeAnUnsubmittedAssignment() {
        var error = assertThrows(BusinessException.class, () -> service.grade(101, 21, grade("80"), TEACHER));
        assertEquals(ErrorCode.CONFLICT, error.getErrorCode());
        assertTrue(error.getMessage().contains("尚未提交"));
        assertEquals(0, gradesWritten);
    }

    @Test
    void resubmissionReplacesPreviousVersionWithoutRaisingTheCount() {
        var first = service.submit(101, new AssignmentSubmitRequest(" 第一版 "), STUDENT);
        service.grade(101, 21, grade("80"), TEACHER);
        var latest = serviceAt(NOW.plusSeconds(1)).submit(101, new AssignmentSubmitRequest("第二版"), STUDENT);
        var items = service.list(PageQuery.defaults(), 11L, 31L, AssignmentStatus.IN_PROGRESS,
                AssignmentSubmissionStatus.SUBMITTED, STUDENT).items();

        assertEquals(first.id(), latest.id());
        assertEquals(NOW.plusSeconds(1), latest.submittedAt());
        assertEquals("第二版", latest.content());
        assertNull(latest.score());
        assertNull(latest.gradedAt());
        assertEquals(1L, items.get(0).submittedCount());
        assertEquals(2L, items.get(0).studentCount());
        assertTrue(items.get(0).mySubmitted());
    }

    @Test
    void startIsInclusiveAndDeadlineIsExclusive() {
        assignment = sample(NOW, NOW.plusHours(1));
        assertEquals(ErrorCode.CONFLICT, assertThrows(BusinessException.class,
                () -> serviceAt(NOW.minusSeconds(1)).submit(101, new AssignmentSubmitRequest("太早"), STUDENT))
                .getErrorCode());
        assertEquals(NOW, service.submit(101, new AssignmentSubmitRequest("刚开始"), STUDENT).submittedAt());
        assertEquals(ErrorCode.CONFLICT, assertThrows(BusinessException.class,
                () -> serviceAt(NOW.plusHours(1)).submit(101, new AssignmentSubmitRequest("太晚"), STUDENT))
                .getErrorCode());
        assertEquals("刚开始", attempts.get(STUDENT.userId()).getContent());
    }

    @Test
    void gradesMustBeIntegersAndRegradeUpdatesStudentVisibleFeedback() {
        service.submit(101, new AssignmentSubmitRequest("正文"), STUDENT);
        for (String invalid : List.of("-1", "100.1", "61.7", "101")) {
            assertEquals(ErrorCode.BAD_REQUEST, assertThrows(BusinessException.class,
                    () -> service.grade(101, 21, grade(invalid), TEACHER)).getErrorCode());
        }
        var firstGrade = service.grade(101, 21, grade("0"), TEACHER);
        assertEquals(0, firstGrade.score());
        serviceAt(NOW.plusSeconds(10)).grade(101, 21,
                new AssignmentGradeRequest(new BigDecimal("100"), "  已复核  "), TEACHER);
        var result = service.detail(101, STUDENT).mySubmission();
        assertEquals(100, result.score());
        assertEquals("已复核", result.comment());
        assertEquals(TEACHER.userId(), result.gradedBy());
        assertEquals(NOW.plusSeconds(10), result.gradedAt());
        assertEquals(2, gradesWritten);
        assertNull(service.detail(101, TEACHER).mySubmission());
    }

    private AssignmentService serviceAt(LocalDateTime time) {
        return new AssignmentServiceImpl(assignments, submissions, scopes,
                Clock.fixed(time.atZone(ZONE).toInstant(), ZONE));
    }

    private AssignmentSummaryRow row(Long studentId) {
        return new AssignmentSummaryRow(101L, assignment.getCourseId(), "软件工程", assignment.getClassId(), "一班",
                assignment.getTitle(), assignment.getStartAt(), assignment.getDeadline(), attempts.size(), 2,
                studentId == null ? null : attempts.containsKey(studentId));
    }

    private static Assignment sample(LocalDateTime start, LocalDateTime deadline) {
        var item = new Assignment(11L, 31L, "作业", "要求", start, deadline, TEACHER.userId());
        item.setId(101L);
        return item;
    }

    private static AssignmentSaveRequest valid(long courseId, long classId) {
        return new AssignmentSaveRequest(courseId, classId, "作业", "要求", NOW.minusHours(1), NOW.plusHours(1));
    }

    private static AssignmentGradeRequest grade(String score) {
        return new AssignmentGradeRequest(new BigDecimal(score), "评语");
    }

    private static <T> T fake(Class<T> type, BiFunction<String, Object[], Object> operation) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> operation.apply(method.getName(), args)));
    }
}
