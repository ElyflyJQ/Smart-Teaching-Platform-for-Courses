package com.courseplatform.module.assignment.service;

import com.courseplatform.module.knowledge.api.KnowledgeLinks;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.assignment.dto.AssignmentDetailResponse;
import com.courseplatform.module.assignment.dto.AssignmentGradeRequest;
import com.courseplatform.module.assignment.dto.AssignmentListItemResponse;
import com.courseplatform.module.assignment.dto.AssignmentOptionsResponse;
import com.courseplatform.module.assignment.dto.AssignmentRosterItemResponse;
import com.courseplatform.module.assignment.dto.AssignmentSaveRequest;
import com.courseplatform.module.assignment.dto.AssignmentSubmissionResponse;
import com.courseplatform.module.assignment.dto.AssignmentSubmitRequest;
import com.courseplatform.module.assignment.entity.Assignment;
import com.courseplatform.module.assignment.entity.AssignmentSubmission;
import com.courseplatform.module.assignment.enums.AssignmentStatus;
import com.courseplatform.module.assignment.enums.AssignmentSubmissionStatus;
import com.courseplatform.module.assignment.mapper.AssignmentMapper;
import com.courseplatform.module.assignment.mapper.AssignmentScopeMapper;
import com.courseplatform.module.assignment.mapper.AssignmentSearch;
import com.courseplatform.module.assignment.mapper.AssignmentSubmissionMapper;
import com.courseplatform.module.assignment.mapper.AssignmentSummaryRow;
import com.courseplatform.security.LoginUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Profile("!shell")
public class AssignmentServiceImpl implements AssignmentService {

    private final AssignmentMapper assignments;
    private final AssignmentSubmissionMapper submissions;
    private final AssignmentScopeMapper scopes;
    @org.springframework.beans.factory.annotation.Autowired
    private KnowledgeLinks knowledge;
    private final Clock clock;

    @Autowired
    public AssignmentServiceImpl(AssignmentMapper assignments, AssignmentSubmissionMapper submissions,
                                 AssignmentScopeMapper scopes) {
        this(assignments, submissions, scopes, Clock.system(ZoneId.of("Asia/Shanghai")));
    }

    /** 测试可注入固定时钟，精确复现开始、截止边界。 */
    AssignmentServiceImpl(AssignmentMapper assignments, AssignmentSubmissionMapper submissions,
                          AssignmentScopeMapper scopes, Clock clock) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.scopes = scopes;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssignmentListItemResponse> list(PageQuery page, Long courseId, Long classId,
            AssignmentStatus status, AssignmentSubmissionStatus submissionStatus, LoginUser operator) {
        boolean teacher = isTeacher(operator);
        boolean admin = isAdmin(operator);
        if (courseId != null) {
            requirePositive(courseId, "课程");
        }
        if (classId != null) {
            requirePositive(classId, "班级");
        }
        var search = new AssignmentSearch(operator.userId(), teacher, admin, courseId, classId, status,
                submissionStatus, now());
        long total = assignments.countVisible(search);
        var items = page.offset() >= total ? List.<AssignmentListItemResponse>of()
                : assignments.selectVisible(search, page.offset(), page.size()).stream()
                        .map(row -> summary(row, search.now())).toList();
        return PageResponse.of(items, total, page.page(), page.size());
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentOptionsResponse options(LoginUser operator) {
        boolean teacher = isTeacher(operator);
        if (isAdmin(operator)) {
            return new AssignmentOptionsResponse(scopes.selectAllCourses(), scopes.selectAllClasses());
        }
        return new AssignmentOptionsResponse(scopes.selectCourses(operator.userId(), teacher),
                scopes.selectClasses(operator.userId(), teacher));
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentDetailResponse detail(long id, LoginUser operator) {
        boolean teacher = isTeacher(operator);
        Assignment assignment = requireAssignment(id, false);
        if (teacher) {
            requireCourseAccess(assignment.getCourseId(), operator);
        } else {
            requireStudentAccess(assignment, operator.userId());
        }
        return detailOf(assignment, teacher ? null : operator.userId());
    }

    @Override
    @Transactional
    public AssignmentDetailResponse create(AssignmentSaveRequest request, LoginUser teacher) {
        requireTeacher(teacher);
        var assignment = validateDefinition(request, teacher, isAdmin(teacher));
        try {
            if (assignments.insert(assignment) != 1 || assignment.getId() == null) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "创建作业失败");
            }
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "课程或班级已变化，请刷新并重试");
        }
        if (request.knowledgeIds()!=null) knowledge.replace(assignment.getCourseId(),KnowledgeLinks.Kind.ASSIGNMENT,assignment.getId(),request.knowledgeIds());
        return detailOf(assignment, null);
    }

    @Override
    @Transactional
    public AssignmentDetailResponse update(long id, AssignmentSaveRequest request, LoginUser teacher) {
        requireTeacher(teacher);
        boolean admin = isAdmin(teacher);
        Assignment current = requireAssignment(id, true);
        requireCourseAccess(current.getCourseId(), teacher);
        var updated = validateDefinition(request, teacher, admin);
        if ((!current.getCourseId().equals(updated.getCourseId()) || !current.getClassId().equals(updated.getClassId()))
                && submissions.hasAny(id)) {
            throw new BusinessException(ErrorCode.CONFLICT, "已有学生提交，不能更换课程或班级");
        }
        updated.setId(id);
        try {
            assignments.updateDefinition(updated);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "课程或班级已变化，请刷新并重试");
        }
        if (request.knowledgeIds()!=null || !current.getCourseId().equals(updated.getCourseId()))
            knowledge.replace(updated.getCourseId(),KnowledgeLinks.Kind.ASSIGNMENT,id,
                    request.knowledgeIds()==null ? java.util.Set.of() : request.knowledgeIds());
        return detailOf(updated, null);
    }

    @Override
    @Transactional
    public AssignmentSubmissionResponse submit(long id, AssignmentSubmitRequest request, LoginUser student) {
        if (isTeacher(student)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅学生可以提交作业");
        }
        // 写操作统一先锁作业行，使截止变更、重交和批改对同一作业串行。
        Assignment assignment = requireAssignment(id, true);
        requireStudentAccess(assignment, student.userId());
        String content = requiredText(request.content(), 10_000, "提交内容");
        LocalDateTime submittedAt = now();
        var status = AssignmentStatus.at(assignment.getStartAt(), assignment.getDeadline(), submittedAt);
        if (status != AssignmentStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.CONFLICT, status == AssignmentStatus.CLOSED
                    ? "作业已截止，不可提交或重交" : "作业尚未开始，不可提交");
        }
        // 重交替换正文并清空旧评分，避免此前的分数对应到新内容。
        submissions.upsertLatest(id, student.userId(), content, submittedAt);
        return submissionOf(submissions.find(id, student.userId()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssignmentRosterItemResponse> roster(long id, PageQuery page, LoginUser teacher) {
        requireTeacher(teacher);
        Assignment assignment = requireAssignment(id, false);
        requireCourseAccess(assignment.getCourseId(), teacher);
        long total = submissions.countRoster(id, assignment.getClassId());
        var items = page.offset() >= total ? List.<AssignmentRosterItemResponse>of()
                : submissions.selectRoster(id, assignment.getClassId(), page.offset(), page.size());
        return PageResponse.of(items, total, page.page(), page.size());
    }

    @Override
    @Transactional
    public AssignmentSubmissionResponse grade(long id, long studentId, AssignmentGradeRequest request,
                                              LoginUser teacher) {
        requireTeacher(teacher);
        requirePositive(studentId, "学生");
        Assignment assignment = requireAssignment(id, true);
        requireCourseAccess(assignment.getCourseId(), teacher);
        if (submissions.find(id, studentId) == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "学生尚未提交，不允许打分");
        }
        int score = requireScore(request);
        String comment = request.comment() == null ? null : request.comment().strip();
        if (comment != null && comment.length() > 1000) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评语最多 1000 个字符");
        }
        submissions.stampGrade(id, studentId, score, comment == null || comment.isEmpty() ? null : comment,
                teacher.userId(), now());
        return submissionOf(submissions.find(id, studentId));
    }

    private Assignment validateDefinition(AssignmentSaveRequest request, LoginUser operator, boolean admin) {
        requirePositive(request.courseId(), "课程");
        requirePositive(request.classId(), "班级");
        String title = requiredText(request.title(), 100, "作业标题");
        String requirement = requiredText(request.requirement(), 10_000, "作业要求");
        LocalDateTime start = request.startAt() == null ? null : request.startAt().truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime deadline = request.deadline() == null ? null : request.deadline().truncatedTo(ChronoUnit.SECONDS);
        if (start == null || deadline == null || !deadline.isAfter(start)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "截止时间必须晚于开始时间");
        }
        // 与 MySQL DATETIME 的年份下限对齐，避免不合法日期进入 JDBC。
        if (start.getYear() < 1000 || deadline.getYear() > 9999) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "作业时间超出可保存范围");
        }
        Long ownerId = scopes.lockCourseOwner(request.courseId());
        if (ownerId == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        if (!admin) {
            checkCourseOwner(ownerId, operator.userId());
        }
        if (!scopes.classExists(request.classId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "班级不存在");
        }
        if (scopes.lockCourseClass(request.courseId(), request.classId()) == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "所选班级未关联到该课程");
        }
        // 作业归属课程负责人；管理员代管教师课程时，作业仍由该教师继续管理。
        return new Assignment(request.courseId(), request.classId(), title, requirement, start, deadline, ownerId);
    }

    private Assignment requireAssignment(long id, boolean lock) {
        requirePositive(id, "作业");
        Assignment assignment = lock ? assignments.lockById(id) : assignments.selectById(id);
        if (assignment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "作业不存在");
        }
        return assignment;
    }

    private void requireCourseAccess(long courseId, LoginUser operator) {
        Long owner = scopes.findCourseOwner(courseId);
        if (owner == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        if (!isAdmin(operator)) {
            checkCourseOwner(owner, operator.userId());
        }
    }

    private void checkCourseOwner(Long owner, long teacherId) {
        if (owner == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        if (owner != teacherId) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能管理本人课程的作业");
        }
    }

    private void requireStudentAccess(Assignment assignment, long studentId) {
        if (!scopes.studentCanAccess(assignment.getCourseId(), assignment.getClassId(), studentId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能访问本人班级关联课程的作业");
        }
    }

    private boolean isTeacher(LoginUser operator) {
        if (operator == null || operator.userId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if ("TEACHER".equals(operator.role()) || "ADMIN".equals(operator.role())) {
            return true;
        }
        if ("STUDENT".equals(operator.role())) {
            return false;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "仅教师、学生和管理员可访问作业管理");
    }

    private boolean isAdmin(LoginUser operator) {
        return operator != null && "ADMIN".equals(operator.role());
    }

    private void requireTeacher(LoginUser operator) {
        if (!isTeacher(operator)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅教师或管理员可管理或批改作业");
        }
    }

    private void requirePositive(Long id, String label) {
        if (id == null || id < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, label + " ID 必须为正整数");
        }
    }

    private String requiredText(String value, int max, String label) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, label + "不能为空");
        }
        String text = value.strip();
        if (text.length() > max) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, label + "最多 " + max + " 个字符");
        }
        return text;
    }

    private int requireScore(AssignmentGradeRequest request) {
        if (request.score() != null) {
            try {
                int score = request.score().intValueExact();
                if (score >= 0 && score <= 100) {
                    return score;
                }
            } catch (ArithmeticException ignored) {
                // 非整数或超出 int，统一返回校验提示。
            }
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "分数必须为 0–100 的整数");
    }

    private AssignmentDetailResponse detailOf(Assignment assignment, Long studentId) {
        AssignmentSummaryRow row = assignments.selectSummary(assignment.getId(), studentId);
        AssignmentSubmission mine = studentId == null ? null : submissions.find(assignment.getId(), studentId);
        return new AssignmentDetailResponse(summary(row, now()), assignment.getRequirement(), submissionOf(mine),
                knowledge==null ? java.util.List.of() : knowledge.tree(KnowledgeLinks.Kind.ASSIGNMENT,assignment.getId()));
    }

    private AssignmentSubmissionResponse submissionOf(AssignmentSubmission submission) {
        return submission == null ? null : new AssignmentSubmissionResponse(submission.getId(),
                submission.getContent(), submission.getSubmittedAt(), submission.getScore(), submission.getComment(),
                submission.getGradedBy(), submission.getGradedAt());
    }

    private AssignmentListItemResponse summary(AssignmentSummaryRow row, LocalDateTime at) {
        return new AssignmentListItemResponse(row.id(), row.courseId(), row.courseName(), row.classId(),
                row.className(), row.title(), row.startAt(), row.deadline(),
                AssignmentStatus.at(row.startAt(), row.deadline(), at), row.submittedCount(), row.studentCount(),
                row.mySubmitted());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
