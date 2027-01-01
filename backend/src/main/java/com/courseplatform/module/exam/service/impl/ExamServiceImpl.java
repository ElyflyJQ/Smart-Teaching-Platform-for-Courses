package com.courseplatform.module.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.course.api.CourseQueryFacade;
import com.courseplatform.module.exam.dto.ExamAnalysisResponse;
import com.courseplatform.module.exam.dto.ExamCreateRequest;
import com.courseplatform.module.exam.dto.ExamDetailResponse;
import com.courseplatform.module.exam.dto.ExamListItemResponse;
import com.courseplatform.module.exam.dto.ExamOption;
import com.courseplatform.module.exam.dto.ExamQuestionDetail;
import com.courseplatform.module.exam.dto.ExamQuestionRequest;
import com.courseplatform.module.exam.dto.ExamResultResponse;
import com.courseplatform.module.exam.dto.ExamSubmitRequest;
import com.courseplatform.module.exam.dto.ExamUpdateRequest;
import com.courseplatform.module.exam.dto.GradeItemRequest;
import com.courseplatform.module.exam.dto.GradeRequest;
import com.courseplatform.module.exam.dto.QuestionAnalysisItem;
import com.courseplatform.module.exam.dto.ResultAnswerDetail;
import com.courseplatform.module.exam.dto.ScoreBucket;
import com.courseplatform.module.exam.dto.StudentAnswerRequest;
import com.courseplatform.module.exam.dto.StudentExamDetailResponse;
import com.courseplatform.module.exam.dto.StudentExamListItemResponse;
import com.courseplatform.module.exam.dto.StudentQuestionView;
import com.courseplatform.module.exam.dto.SubmissionAnswerDetail;
import com.courseplatform.module.exam.dto.SubmissionDetailResponse;
import com.courseplatform.module.exam.dto.SubmissionListItemResponse;
import com.courseplatform.module.exam.entity.Exam;
import com.courseplatform.module.exam.entity.ExamAnswer;
import com.courseplatform.module.exam.entity.ExamClass;
import com.courseplatform.module.exam.entity.ExamQuestion;
import com.courseplatform.module.exam.entity.ExamSubmission;
import com.courseplatform.module.exam.enums.ExamStatus;
import com.courseplatform.module.exam.enums.SubmissionStatus;
import com.courseplatform.module.exam.mapper.ExamAnswerMapper;
import com.courseplatform.module.exam.mapper.ExamClassMapper;
import com.courseplatform.module.exam.mapper.ExamQuestionMapper;
import com.courseplatform.module.exam.mapper.ExamSubmissionMapper;
import com.courseplatform.module.exam.mapper.ExamMapper;
import com.courseplatform.module.exam.service.ExamService;
import com.courseplatform.module.question.api.QuestionBrief;
import com.courseplatform.module.question.api.QuestionQueryFacade;
import com.courseplatform.module.schoolclass.api.ClassBrief;
import com.courseplatform.module.schoolclass.api.ClassQueryFacade;
import com.courseplatform.module.user.api.UserAccountFacade;
import com.courseplatform.module.user.api.UserAccountInfo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考试管理业务实现（成员 C）。
 *
 * <p>教师端负责考试创建组卷、列表筛选、编辑删除、交卷查看、主观题批阅和结果分析；
 * 学生端负责查看自己班级的考试、作答交卷和查看成绩。交卷时客观题按题型作答方式
 * 自动判分（单选/判断比较单个 key，多选按选项集合比较，填空忽略首尾空格和大小写），
 * 主观题由教师逐题打分，所有主观题都打完后整份交卷才算已出分。</p>
 *
 * <p>跨模块只读取 QuestionQueryFacade、ClassQueryFacade、UserAccountFacade、CourseQueryFacade 四个端口，
 * 不直接访问其它模块的表。仅非 shell profile 加载。</p>
 */
@Service
@Profile("!shell")
public class ExamServiceImpl implements ExamService {

    private static final String MODE_SINGLE_CHOICE = "SINGLE_CHOICE";
    private static final String MODE_MULTIPLE_CHOICE = "MULTIPLE_CHOICE";
    private static final String MODE_TRUE_FALSE = "TRUE_FALSE";
    private static final String MODE_FILL_BLANK = "FILL_BLANK";
    private static final String MODE_SUBJECTIVE = "SUBJECTIVE";

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal PASS_PERCENT = BigDecimal.valueOf(60);
    private static final int SCORE_SCALE = 2;

    private static final List<String> BUCKET_LABELS = List.of(
            "0-59分", "60-69分", "70-79分", "80-89分", "90-100分");

    private final ExamMapper examMapper;
    private final ExamClassMapper examClassMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final ExamSubmissionMapper examSubmissionMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final QuestionQueryFacade questionQueryFacade;
    private final ClassQueryFacade classQueryFacade;
    private final UserAccountFacade userAccountFacade;
    private final CourseQueryFacade courseQueryFacade;
    private final ObjectMapper objectMapper;

    public ExamServiceImpl(ExamMapper examMapper,
                           ExamClassMapper examClassMapper,
                           ExamQuestionMapper examQuestionMapper,
                           ExamSubmissionMapper examSubmissionMapper,
                           ExamAnswerMapper examAnswerMapper,
                           QuestionQueryFacade questionQueryFacade,
                           ClassQueryFacade classQueryFacade,
                           UserAccountFacade userAccountFacade,
                           CourseQueryFacade courseQueryFacade,
                           ObjectMapper objectMapper) {
        this.examMapper = examMapper;
        this.examClassMapper = examClassMapper;
        this.examQuestionMapper = examQuestionMapper;
        this.examSubmissionMapper = examSubmissionMapper;
        this.examAnswerMapper = examAnswerMapper;
        this.questionQueryFacade = questionQueryFacade;
        this.classQueryFacade = classQueryFacade;
        this.userAccountFacade = userAccountFacade;
        this.courseQueryFacade = courseQueryFacade;
        this.objectMapper = objectMapper;
    }

    // ==================== 教师端 ====================

    @Override
    @Transactional(readOnly = true)
    public List<ExamListItemResponse> listExams(Long teacherId, String courseName, String status, String keyword,
                                                String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        ExamStatus statusFilter = parseExamStatus(status);
        String course = StringUtils.hasText(courseName) ? courseName.trim() : null;
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        LambdaQueryWrapper<Exam> query = Wrappers.<Exam>lambdaQuery();
        if (!admin) {
            query.eq(Exam::getCreatedBy, teacherId);
        }
        query
                .eq(course != null, Exam::getCourseName, course)
                .like(kw != null, Exam::getName, kw)
                .orderByDesc(Exam::getStartTime)
                .orderByDesc(Exam::getId);
        List<Exam> exams = examMapper.selectList(query);
        if (statusFilter != null) {
            exams = exams.stream()
                    .filter(exam -> ExamStatus.of(exam.getStartTime(), exam.getEndTime()) == statusFilter)
                    .collect(Collectors.toList());
        }
        if (exams.isEmpty()) {
            return List.of();
        }
        List<Long> examIds = exams.stream().map(Exam::getId).collect(Collectors.toList());
        List<ExamClass> examClasses = examClassMapper.selectList(
                Wrappers.<ExamClass>lambdaQuery().in(ExamClass::getExamId, examIds));
        Map<Long, List<Long>> classIdsByExam = examClasses.stream()
                .collect(Collectors.groupingBy(ExamClass::getExamId,
                        Collectors.mapping(ExamClass::getClassId, Collectors.toList())));
        Map<Long, ClassBrief> classBriefs = loadClassBriefs(classIdsByExam.values());

        Map<Long, List<ExamQuestion>> questionsByExam = examQuestionMapper.selectList(
                        Wrappers.<ExamQuestion>lambdaQuery().in(ExamQuestion::getExamId, examIds))
                .stream()
                .collect(Collectors.groupingBy(ExamQuestion::getExamId));

        Map<Long, List<ExamSubmission>> submissionsByExam = examSubmissionMapper.selectList(
                        Wrappers.<ExamSubmission>lambdaQuery().in(ExamSubmission::getExamId, examIds))
                .stream()
                .collect(Collectors.groupingBy(ExamSubmission::getExamId));

        List<ExamListItemResponse> result = new ArrayList<>();
        for (Exam exam : exams) {
            List<Long> classIds = classIdsByExam.getOrDefault(exam.getId(), List.of());
            List<ClassBrief> briefs = classIds.stream()
                    .map(classBriefs::get)
                    .filter(Objects::nonNull)
                    .sorted((a, b) -> a.name().compareTo(b.name()))
                    .collect(Collectors.toList());
            List<String> classNames = briefs.stream().map(ClassBrief::name).collect(Collectors.toList());
            int studentCount = briefs.stream().mapToInt(brief -> (int) brief.studentCount()).sum();

            List<ExamQuestion> examQuestions = questionsByExam.getOrDefault(exam.getId(), List.of());
            BigDecimal totalScore = examQuestions.stream()
                    .map(eq -> nz(eq.getScore()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            List<ExamSubmission> submissions = submissionsByExam.getOrDefault(exam.getId(), List.of());
            int gradedCount = (int) submissions.stream()
                    .filter(s -> SubmissionStatus.GRADED.name().equals(s.getStatus()))
                    .count();

            result.add(new ExamListItemResponse(
                    exam.getId(),
                    exam.getName(),
                    exam.getCourseName(),
                    exam.getDurationMinutes(),
                    exam.getStartTime(),
                    exam.getEndTime(),
                    ExamStatus.of(exam.getStartTime(), exam.getEndTime()).name(),
                    classNames,
                    examQuestions.size(),
                    totalScore,
                    studentCount,
                    submissions.size(),
                    gradedCount
            ));
        }
        return result;
    }

    @Override
    @Transactional
    public ExamDetailResponse createExam(Long teacherId, ExamCreateRequest request, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        String course = request.courseName().trim();
        requireVisibleCourseName(course, teacherId, operatorRole);
        NormalizedExamData data = validateExamPayload(admin, teacherId, request.name(), course,
                request.startTime(), request.endTime(), request.classIds(), request.questions());
        requireUniqueExamName(teacherId, course, data.name(), null);

        Exam exam = new Exam();
        exam.setName(data.name());
        exam.setCourseName(course);
        exam.setDurationMinutes(request.durationMinutes());
        exam.setStartTime(request.startTime());
        exam.setEndTime(request.endTime());
        exam.setCreatedBy(teacherId);
        try {
            examMapper.insert(exam);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.CONFLICT, "该课程下已存在同名考试");
        }
        insertExamClasses(exam.getId(), data.classIds());
        insertExamQuestions(exam.getId(), data.questions());
        return buildDetail(examMapper.selectById(exam.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public ExamDetailResponse getExam(Long teacherId, Long examId, String operatorRole) {
        Exam exam = requireOwnedExam(teacherId, examId, operatorRole);
        return buildDetail(exam);
    }

    @Override
    @Transactional
    public ExamDetailResponse updateExam(Long teacherId, Long examId, ExamUpdateRequest request,
                                         String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        Exam exam = requireOwnedExam(teacherId, examId, operatorRole);
        requireEditable(exam, "修改");
        String course = request.courseName().trim();
        requireVisibleCourseName(course, teacherId, operatorRole);
        NormalizedExamData data = validateExamPayload(admin, teacherId, request.name(), course,
                request.startTime(), request.endTime(), request.classIds(), request.questions());
        requireUniqueExamName(exam.getCreatedBy(), course, data.name(), examId);

        exam.setName(data.name());
        exam.setCourseName(course);
        exam.setDurationMinutes(request.durationMinutes());
        exam.setStartTime(request.startTime());
        exam.setEndTime(request.endTime());
        try {
            examMapper.updateById(exam);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.CONFLICT, "该课程下已存在同名考试");
        }
        examClassMapper.delete(Wrappers.<ExamClass>lambdaQuery().eq(ExamClass::getExamId, examId));
        examQuestionMapper.delete(Wrappers.<ExamQuestion>lambdaQuery().eq(ExamQuestion::getExamId, examId));
        insertExamClasses(examId, data.classIds());
        insertExamQuestions(examId, data.questions());
        return buildDetail(examMapper.selectById(examId));
    }

    @Override
    @Transactional
    public void deleteExam(Long teacherId, Long examId, String operatorRole) {
        Exam exam = requireOwnedExam(teacherId, examId, operatorRole);
        requireEditable(exam, "删除");
        examClassMapper.delete(Wrappers.<ExamClass>lambdaQuery().eq(ExamClass::getExamId, examId));
        examQuestionMapper.delete(Wrappers.<ExamQuestion>lambdaQuery().eq(ExamQuestion::getExamId, examId));
        try {
            examMapper.deleteById(examId);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.CONFLICT, "已有学生交卷，不能删除");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubmissionListItemResponse> listSubmissions(Long teacherId, Long examId, String operatorRole) {
        requireOwnedExam(teacherId, examId, operatorRole);
        List<ExamSubmission> submissions = examSubmissionMapper.selectList(
                Wrappers.<ExamSubmission>lambdaQuery()
                        .eq(ExamSubmission::getExamId, examId)
                        .orderByAsc(ExamSubmission::getSubmittedAt)
                        .orderByAsc(ExamSubmission::getId));
        if (submissions.isEmpty()) {
            return List.of();
        }
        List<ExamQuestion> examQuestions = loadExamQuestions(examId);
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        List<Long> submissionIds = submissions.stream().map(ExamSubmission::getId).collect(Collectors.toList());
        Map<Long, List<ExamAnswer>> answersBySubmission = examAnswerMapper.selectList(
                        Wrappers.<ExamAnswer>lambdaQuery().in(ExamAnswer::getSubmissionId, submissionIds))
                .stream()
                .collect(Collectors.groupingBy(ExamAnswer::getSubmissionId));

        List<SubmissionListItemResponse> result = new ArrayList<>();
        for (ExamSubmission submission : submissions) {
            UserAccountInfo info = userAccountFacade.findUserById(submission.getStudentId());
            int pendingSubjectiveCount = (int) answersBySubmission
                    .getOrDefault(submission.getId(), List.of())
                    .stream()
                    .filter(answer -> answer.getScore() == null
                            && isSubjectiveBrief(briefs.get(answer.getQuestionId())))
                    .count();
            result.add(new SubmissionListItemResponse(
                    submission.getId(),
                    submission.getStudentId(),
                    studentNoOf(info),
                    studentNameOf(info),
                    submission.getStatus(),
                    nz(submission.getObjectiveScore()),
                    nz(submission.getSubjectiveScore()),
                    nz(submission.getTotalScore()),
                    submission.getSubmittedAt(),
                    submission.getGradedAt(),
                    pendingSubjectiveCount
            ));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionDetailResponse getSubmission(Long teacherId, Long submissionId, String operatorRole) {
        ExamSubmission submission = requireSubmission(submissionId);
        Exam exam = requireOwnedExam(teacherId, submission.getExamId(), operatorRole);
        return buildSubmissionDetail(exam, submission);
    }

    @Override
    @Transactional
    public SubmissionDetailResponse gradeSubmission(Long teacherId, Long submissionId, GradeRequest request,
                                                   String operatorRole) {
        ExamSubmission submission = requireSubmission(submissionId);
        Exam exam = requireOwnedExam(teacherId, submission.getExamId(), operatorRole);

        List<ExamQuestion> examQuestions = loadExamQuestions(exam.getId());
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        Map<Long, BigDecimal> fullScores = examQuestions.stream()
                .collect(Collectors.toMap(ExamQuestion::getQuestionId, eq -> nz(eq.getScore()), (a, b) -> a));
        List<ExamAnswer> answers = examAnswerMapper.selectList(
                Wrappers.<ExamAnswer>lambdaQuery().eq(ExamAnswer::getSubmissionId, submissionId));
        Map<Long, ExamAnswer> answerById = answers.stream()
                .collect(Collectors.toMap(ExamAnswer::getId, Function.identity()));

        Set<Long> seen = new HashSet<>();
        for (GradeItemRequest item : request.answers()) {
            if (!seen.add(item.answerId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "批阅列表中有重复的作答记录");
            }
            ExamAnswer answer = answerById.get(item.answerId());
            if (answer == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "作答记录不属于这份交卷");
            }
            if (!isSubjectiveBrief(briefs.get(answer.getQuestionId()))) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "客观题由系统自动判分，不能手动修改分数");
            }
            BigDecimal fullScore = fullScores.getOrDefault(answer.getQuestionId(), BigDecimal.ZERO);
            if (item.score().compareTo(BigDecimal.ZERO) < 0 || item.score().compareTo(fullScore) > 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST,
                        "主观题得分必须在 0 到 " + fullScore.stripTrailingZeros().toPlainString() + " 之间");
            }
        }

        for (GradeItemRequest item : request.answers()) {
            ExamAnswer answer = answerById.get(item.answerId());
            answer.setScore(item.score());
            examAnswerMapper.updateById(answer);
        }

        BigDecimal subjectiveTotal = BigDecimal.ZERO;
        int pendingCount = 0;
        for (ExamAnswer answer : answers) {
            if (!isSubjectiveBrief(briefs.get(answer.getQuestionId()))) {
                continue;
            }
            if (answer.getScore() == null) {
                pendingCount++;
            } else {
                subjectiveTotal = subjectiveTotal.add(answer.getScore());
            }
        }
        BigDecimal objective = nz(submission.getObjectiveScore());
        submission.setSubjectiveScore(subjectiveTotal.setScale(SCORE_SCALE, RoundingMode.HALF_UP));
        submission.setTotalScore(objective.add(subjectiveTotal).setScale(SCORE_SCALE, RoundingMode.HALF_UP));
        if (pendingCount == 0) {
            submission.setStatus(SubmissionStatus.GRADED.name());
            if (submission.getGradedAt() == null) {
                submission.setGradedAt(LocalDateTime.now());
            }
        } else {
            submission.setStatus(SubmissionStatus.SUBMITTED.name());
        }
        examSubmissionMapper.updateById(submission);
        return buildSubmissionDetail(exam, examSubmissionMapper.selectById(submissionId));
    }

    @Override
    @Transactional(readOnly = true)
    public ExamAnalysisResponse getAnalysis(Long teacherId, Long examId, String operatorRole) {
        Exam exam = requireOwnedExam(teacherId, examId, operatorRole);
        List<ExamQuestion> examQuestions = loadExamQuestions(examId);
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        BigDecimal fullScore = examQuestions.stream()
                .map(eq -> nz(eq.getScore()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal passLine = fullScore.multiply(PASS_PERCENT).divide(HUNDRED, SCORE_SCALE, RoundingMode.HALF_UP);

        List<Long> classIds = examClassMapper.selectList(
                        Wrappers.<ExamClass>lambdaQuery().eq(ExamClass::getExamId, examId))
                .stream()
                .map(ExamClass::getClassId)
                .collect(Collectors.toList());
        int studentCount = classQueryFacade.findClassBriefs(classIds).stream()
                .mapToInt(brief -> (int) brief.studentCount())
                .sum();

        List<ExamSubmission> submissions = examSubmissionMapper.selectList(
                Wrappers.<ExamSubmission>lambdaQuery().eq(ExamSubmission::getExamId, examId));
        List<ExamSubmission> graded = submissions.stream()
                .filter(s -> SubmissionStatus.GRADED.name().equals(s.getStatus()))
                .collect(Collectors.toList());

        BigDecimal avgScore = null;
        BigDecimal maxScore = null;
        BigDecimal minScore = null;
        BigDecimal passRate = null;
        int[] bucketCounts = new int[BUCKET_LABELS.size()];
        if (!graded.isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            int passCount = 0;
            for (ExamSubmission submission : graded) {
                BigDecimal total = nz(submission.getTotalScore());
                sum = sum.add(total);
                if (maxScore == null || total.compareTo(maxScore) > 0) {
                    maxScore = total;
                }
                if (minScore == null || total.compareTo(minScore) < 0) {
                    minScore = total;
                }
                if (total.compareTo(passLine) >= 0) {
                    passCount++;
                }
                bucketCounts[bucketIndex(total, fullScore)]++;
            }
            avgScore = sum.divide(BigDecimal.valueOf(graded.size()), SCORE_SCALE, RoundingMode.HALF_UP);
            passRate = percent(passCount, graded.size());
        }
        List<ScoreBucket> distribution = new ArrayList<>();
        for (int i = 0; i < BUCKET_LABELS.size(); i++) {
            distribution.add(new ScoreBucket(BUCKET_LABELS.get(i), bucketCounts[i]));
        }

        List<Long> submissionIds = submissions.stream().map(ExamSubmission::getId).collect(Collectors.toList());
        Map<Long, List<ExamAnswer>> answersByQuestion = submissionIds.isEmpty()
                ? Map.of()
                : examAnswerMapper.selectList(
                                Wrappers.<ExamAnswer>lambdaQuery().in(ExamAnswer::getSubmissionId, submissionIds))
                        .stream()
                        .collect(Collectors.groupingBy(ExamAnswer::getQuestionId));

        List<QuestionAnalysisItem> items = new ArrayList<>();
        for (ExamQuestion eq : examQuestions) {
            QuestionBrief brief = briefs.get(eq.getQuestionId());
            if (brief == null) {
                continue;
            }
            List<ExamAnswer> questionAnswers = answersByQuestion.getOrDefault(eq.getQuestionId(), List.of());
            BigDecimal questionFull = nz(eq.getScore());
            if (MODE_SUBJECTIVE.equals(brief.answerMode())) {
                int gradedAnswers = 0;
                int pendingAnswers = 0;
                BigDecimal scoreSum = BigDecimal.ZERO;
                for (ExamAnswer answer : questionAnswers) {
                    if (answer.getScore() == null) {
                        pendingAnswers++;
                    } else {
                        gradedAnswers++;
                        scoreSum = scoreSum.add(answer.getScore());
                    }
                }
                BigDecimal avg = gradedAnswers == 0
                        ? null
                        : scoreSum.divide(BigDecimal.valueOf(gradedAnswers), SCORE_SCALE, RoundingMode.HALF_UP);
                items.add(new QuestionAnalysisItem(brief.id(), brief.stem(), brief.answerMode(), brief.difficulty(),
                        questionFull, questionAnswers.size(), null, null, gradedAnswers, pendingAnswers, avg));
            } else {
                int correctCount = 0;
                BigDecimal scoreSum = BigDecimal.ZERO;
                for (ExamAnswer answer : questionAnswers) {
                    if (Boolean.TRUE.equals(answer.getIsCorrect())) {
                        correctCount++;
                    }
                    if (answer.getScore() != null) {
                        scoreSum = scoreSum.add(answer.getScore());
                    }
                }
                BigDecimal correctRate = percent(correctCount, questionAnswers.size());
                BigDecimal avg = questionAnswers.isEmpty()
                        ? null
                        : scoreSum.divide(BigDecimal.valueOf(questionAnswers.size()), SCORE_SCALE, RoundingMode.HALF_UP);
                items.add(new QuestionAnalysisItem(brief.id(), brief.stem(), brief.answerMode(), brief.difficulty(),
                        questionFull, questionAnswers.size(), correctCount, correctRate, null, null, avg));
            }
        }

        return new ExamAnalysisResponse(
                exam.getId(),
                exam.getName(),
                fullScore,
                passLine,
                studentCount,
                submissions.size(),
                graded.size(),
                submissions.size() - graded.size(),
                avgScore,
                maxScore,
                minScore,
                passRate,
                distribution,
                items
        );
    }

    // ==================== 学生端 ====================

    @Override
    @Transactional(readOnly = true)
    public List<StudentExamListItemResponse> listStudentExams(Long studentId) {
        List<Long> studentClassIds = classQueryFacade.findClassIdsByStudentId(studentId);
        if (studentClassIds.isEmpty()) {
            return List.of();
        }
        List<Long> examIds = examClassMapper.selectList(
                        Wrappers.<ExamClass>lambdaQuery().in(ExamClass::getClassId, studentClassIds))
                .stream()
                .map(ExamClass::getExamId)
                .distinct()
                .collect(Collectors.toList());
        if (examIds.isEmpty()) {
            return List.of();
        }
        List<Exam> exams = examMapper.selectList(Wrappers.<Exam>lambdaQuery()
                .in(Exam::getId, examIds)
                .orderByDesc(Exam::getStartTime)
                .orderByDesc(Exam::getId));
        Map<Long, ExamSubmission> submissionByExam = examSubmissionMapper.selectList(
                        Wrappers.<ExamSubmission>lambdaQuery()
                                .eq(ExamSubmission::getStudentId, studentId)
                                .in(ExamSubmission::getExamId, examIds))
                .stream()
                .collect(Collectors.toMap(ExamSubmission::getExamId, Function.identity(), (a, b) -> a));
        Map<Long, List<ExamQuestion>> questionsByExam = examQuestionMapper.selectList(
                        Wrappers.<ExamQuestion>lambdaQuery().in(ExamQuestion::getExamId, examIds))
                .stream()
                .collect(Collectors.groupingBy(ExamQuestion::getExamId));

        List<StudentExamListItemResponse> result = new ArrayList<>();
        for (Exam exam : exams) {
            List<ExamQuestion> examQuestions = questionsByExam.getOrDefault(exam.getId(), List.of());
            BigDecimal totalScore = examQuestions.stream()
                    .map(eq -> nz(eq.getScore()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            ExamStatus status = ExamStatus.of(exam.getStartTime(), exam.getEndTime());
            ExamSubmission submission = submissionByExam.get(exam.getId());
            String submissionStatus = submission == null ? null : submission.getStatus();
            BigDecimal myTotalScore = (submission != null
                    && SubmissionStatus.GRADED.name().equals(submission.getStatus()))
                    ? nz(submission.getTotalScore())
                    : null;
            boolean canTake = status == ExamStatus.IN_PROGRESS && submission == null;
            result.add(new StudentExamListItemResponse(
                    exam.getId(),
                    exam.getName(),
                    exam.getCourseName(),
                    exam.getDurationMinutes(),
                    exam.getStartTime(),
                    exam.getEndTime(),
                    status.name(),
                    totalScore,
                    examQuestions.size(),
                    submissionStatus,
                    myTotalScore,
                    canTake
            ));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentExamDetailResponse getStudentExam(Long studentId, Long examId) {
        Exam exam = requireEligibleExam(studentId, examId);
        ExamStatus status = ExamStatus.of(exam.getStartTime(), exam.getEndTime());
        if (status == ExamStatus.NOT_STARTED) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "考试尚未开始，请到开始时间后再进入");
        }
        if (status == ExamStatus.ENDED) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "考试已结束，不能再进入作答");
        }
        Long submitted = examSubmissionMapper.selectCount(Wrappers.<ExamSubmission>lambdaQuery()
                .eq(ExamSubmission::getExamId, examId)
                .eq(ExamSubmission::getStudentId, studentId));
        if (submitted != null && submitted > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "你已经交过卷，不能重复作答");
        }
        List<ExamQuestion> examQuestions = loadExamQuestions(examId);
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        List<StudentQuestionView> views = new ArrayList<>();
        BigDecimal totalScore = BigDecimal.ZERO;
        for (ExamQuestion eq : examQuestions) {
            QuestionBrief brief = briefs.get(eq.getQuestionId());
            if (brief == null) {
                continue;
            }
            BigDecimal score = nz(eq.getScore());
            totalScore = totalScore.add(score);
            views.add(new StudentQuestionView(
                    brief.id(),
                    brief.stem(),
                    brief.answerMode(),
                    parseOptions(brief.optionsJson()),
                    score,
                    eq.getSortOrder() == null ? 0 : eq.getSortOrder()
            ));
        }
        return new StudentExamDetailResponse(
                exam.getId(),
                exam.getName(),
                exam.getCourseName(),
                exam.getDurationMinutes(),
                exam.getStartTime(),
                exam.getEndTime(),
                status.name(),
                totalScore,
                views
        );
    }

    @Override
    @Transactional
    public ExamResultResponse submitExam(Long studentId, Long examId, ExamSubmitRequest request) {
        Exam exam = requireEligibleExam(studentId, examId);
        ExamStatus status = ExamStatus.of(exam.getStartTime(), exam.getEndTime());
        if (status == ExamStatus.NOT_STARTED) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "考试尚未开始，不能交卷");
        }
        if (status == ExamStatus.ENDED) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "考试已结束，不能交卷");
        }
        Long existing = examSubmissionMapper.selectCount(Wrappers.<ExamSubmission>lambdaQuery()
                .eq(ExamSubmission::getExamId, examId)
                .eq(ExamSubmission::getStudentId, studentId));
        if (existing != null && existing > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "你已经交过卷，不能重复提交");
        }

        List<ExamQuestion> examQuestions = loadExamQuestions(examId);
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        Map<Long, String> answerMap = new HashMap<>();
        for (StudentAnswerRequest item : request.answers()) {
            if (answerMap.containsKey(item.questionId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "提交的答案中有重复的题目");
            }
            answerMap.put(item.questionId(), item.answerText());
        }
        Set<Long> examQuestionIds = examQuestions.stream()
                .map(ExamQuestion::getQuestionId)
                .collect(Collectors.toSet());
        for (Long questionId : answerMap.keySet()) {
            if (!examQuestionIds.contains(questionId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "提交的答案中包含不属于本试卷的题目");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal objectiveScore = BigDecimal.ZERO;
        boolean hasSubjective = false;
        List<ExamAnswer> answerEntities = new ArrayList<>();
        for (ExamQuestion eq : examQuestions) {
            QuestionBrief brief = briefs.get(eq.getQuestionId());
            if (brief == null) {
                continue;
            }
            String studentText = normalizeAnswerText(answerMap.get(eq.getQuestionId()));
            BigDecimal fullScore = nz(eq.getScore());
            ExamAnswer answer = new ExamAnswer();
            answer.setQuestionId(eq.getQuestionId());
            answer.setAnswerText(studentText);
            if (isSubjectiveBrief(brief)) {
                hasSubjective = true;
                answer.setIsCorrect(null);
                answer.setScore(null);
            } else {
                boolean correct = isObjectiveCorrect(brief, studentText);
                answer.setIsCorrect(correct);
                BigDecimal earned = correct ? fullScore : BigDecimal.ZERO;
                answer.setScore(earned);
                objectiveScore = objectiveScore.add(earned);
            }
            answerEntities.add(answer);
        }

        BigDecimal objectiveRounded = objectiveScore.setScale(SCORE_SCALE, RoundingMode.HALF_UP);
        ExamSubmission submission = new ExamSubmission();
        submission.setExamId(examId);
        submission.setStudentId(studentId);
        submission.setObjectiveScore(objectiveRounded);
        submission.setSubjectiveScore(BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP));
        submission.setTotalScore(objectiveRounded);
        submission.setSubmittedAt(now);
        if (hasSubjective) {
            submission.setStatus(SubmissionStatus.SUBMITTED.name());
        } else {
            submission.setStatus(SubmissionStatus.GRADED.name());
            submission.setGradedAt(now);
        }
        try {
            examSubmissionMapper.insert(submission);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.CONFLICT, "你已经交过卷，不能重复提交");
        }
        for (ExamAnswer answer : answerEntities) {
            answer.setSubmissionId(submission.getId());
            examAnswerMapper.insert(answer);
        }
        return buildResult(exam, submission);
    }

    @Override
    @Transactional(readOnly = true)
    public ExamResultResponse getStudentResult(Long studentId, Long examId) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "考试不存在");
        }
        ExamSubmission submission = examSubmissionMapper.selectOne(Wrappers.<ExamSubmission>lambdaQuery()
                .eq(ExamSubmission::getExamId, examId)
                .eq(ExamSubmission::getStudentId, studentId));
        if (submission == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "你还没有交卷，暂无成绩");
        }
        return buildResult(exam, submission);
    }

    // ==================== 内部辅助 ====================

    private record NormalizedExamData(
            String name,
            String courseName,
            List<Long> classIds,
            List<ExamQuestionRequest> questions
    ) {
    }

    private Exam requireOwnedExam(Long teacherId, Long examId, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "考试不存在");
        }
        if (!admin && !Objects.equals(exam.getCreatedBy(), teacherId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己创建的考试");
        }
        return exam;
    }

    private Exam requireEligibleExam(Long studentId, Long examId) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "考试不存在");
        }
        List<Long> studentClassIds = classQueryFacade.findClassIdsByStudentId(studentId);
        boolean eligible = false;
        if (!studentClassIds.isEmpty()) {
            Long count = examClassMapper.selectCount(Wrappers.<ExamClass>lambdaQuery()
                    .eq(ExamClass::getExamId, examId)
                    .in(ExamClass::getClassId, studentClassIds));
            eligible = count != null && count > 0;
        }
        if (!eligible) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "你所在的班级没有这场考试");
        }
        return exam;
    }

    private ExamSubmission requireSubmission(Long submissionId) {
        ExamSubmission submission = examSubmissionMapper.selectById(submissionId);
        if (submission == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "交卷记录不存在");
        }
        return submission;
    }

    private boolean requireManager(Long operatorId, String operatorRole) {
        if (operatorId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!"TEACHER".equals(operatorRole) && !"ADMIN".equals(operatorRole)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅教师或管理员可管理考试");
        }
        return "ADMIN".equals(operatorRole);
    }

    private void requireVisibleCourseName(String courseName, Long operatorId, String operatorRole) {
        boolean visible = courseQueryFacade.listVisibleForStaff(operatorId, operatorRole).stream()
                .anyMatch(course -> course.name().equals(courseName));
        if (!visible) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "所属课程不存在或当前账号无权使用");
        }
    }

    private void requireEditable(Exam exam, String action) {
        ExamStatus status = ExamStatus.of(exam.getStartTime(), exam.getEndTime());
        if (status != ExamStatus.NOT_STARTED) {
            throw new BusinessException(ErrorCode.CONFLICT, "考试已开始或已结束，不能" + action);
        }
        Long submissions = examSubmissionMapper.selectCount(Wrappers.<ExamSubmission>lambdaQuery()
                .eq(ExamSubmission::getExamId, exam.getId()));
        if (submissions != null && submissions > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "已有学生交卷，不能" + action);
        }
    }

    private void requireUniqueExamName(Long teacherId, String courseName, String name, Long excludeExamId) {
        Long count = examMapper.selectCount(Wrappers.<Exam>lambdaQuery()
                .eq(Exam::getCreatedBy, teacherId)
                .eq(Exam::getCourseName, courseName)
                .eq(Exam::getName, name)
                .ne(excludeExamId != null, Exam::getId, excludeExamId));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该课程下已存在同名考试");
        }
    }

    private NormalizedExamData validateExamPayload(boolean admin,
                                                   Long teacherId,
                                                   String name,
                                                   String courseName,
                                                   LocalDateTime startTime,
                                                   LocalDateTime endTime,
                                                   List<Long> classIds,
                                                   List<ExamQuestionRequest> questions) {
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "结束时间必须晚于开始时间");
        }
        List<Long> distinctClassIds = classIds.stream().distinct().collect(Collectors.toList());
        List<ClassBrief> foundClasses = classQueryFacade.findClassBriefs(distinctClassIds);
        if (foundClasses.size() != distinctClassIds.size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "所选班级中有不存在的班级，请刷新后重试");
        }
        List<Long> questionIds = questions.stream()
                .map(ExamQuestionRequest::questionId)
                .collect(Collectors.toList());
        if (new HashSet<>(questionIds).size() != questionIds.size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "试卷中有重复选择的题目");
        }
        List<QuestionBrief> briefs = questionQueryFacade.findQuestions(questionIds);
        if (briefs.size() != questionIds.size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "所选题目中有不存在的题目，请刷新后重试");
        }
        for (QuestionBrief brief : briefs) {
            if (!admin && !Objects.equals(brief.createdBy(), teacherId)) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "只能选择自己创建的题目");
            }
        }
        return new NormalizedExamData(name.trim(), courseName.trim(), distinctClassIds, questions);
    }

    private void insertExamClasses(Long examId, List<Long> classIds) {
        for (Long classId : classIds) {
            ExamClass examClass = new ExamClass();
            examClass.setExamId(examId);
            examClass.setClassId(classId);
            examClassMapper.insert(examClass);
        }
    }

    private void insertExamQuestions(Long examId, List<ExamQuestionRequest> questions) {
        int sortOrder = 1;
        for (ExamQuestionRequest item : questions) {
            ExamQuestion examQuestion = new ExamQuestion();
            examQuestion.setExamId(examId);
            examQuestion.setQuestionId(item.questionId());
            examQuestion.setScore(item.score().setScale(SCORE_SCALE, RoundingMode.HALF_UP));
            examQuestion.setSortOrder(sortOrder++);
            examQuestionMapper.insert(examQuestion);
        }
    }

    private ExamDetailResponse buildDetail(Exam exam) {
        List<Long> classIds = examClassMapper.selectList(
                        Wrappers.<ExamClass>lambdaQuery().eq(ExamClass::getExamId, exam.getId()))
                .stream()
                .map(ExamClass::getClassId)
                .collect(Collectors.toList());
        List<ClassBrief> classes = classQueryFacade.findClassBriefs(classIds);
        int studentCount = classes.stream().mapToInt(brief -> (int) brief.studentCount()).sum();

        List<ExamQuestion> examQuestions = loadExamQuestions(exam.getId());
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        List<ExamQuestionDetail> questionDetails = new ArrayList<>();
        BigDecimal totalScore = BigDecimal.ZERO;
        for (ExamQuestion eq : examQuestions) {
            BigDecimal score = nz(eq.getScore());
            totalScore = totalScore.add(score);
            QuestionBrief brief = briefs.get(eq.getQuestionId());
            if (brief == null) {
                continue;
            }
            questionDetails.add(new ExamQuestionDetail(
                    brief.id(),
                    brief.stem(),
                    brief.answerMode(),
                    brief.difficulty(),
                    brief.bankName(),
                    brief.typeName(),
                    parseOptions(brief.optionsJson()),
                    brief.answer(),
                    brief.analysis(),
                    score,
                    eq.getSortOrder() == null ? 0 : eq.getSortOrder()
            ));
        }
        Long submissions = examSubmissionMapper.selectCount(
                Wrappers.<ExamSubmission>lambdaQuery().eq(ExamSubmission::getExamId, exam.getId()));
        int submittedCount = submissions == null ? 0 : submissions.intValue();
        ExamStatus status = ExamStatus.of(exam.getStartTime(), exam.getEndTime());
        boolean canModify = status == ExamStatus.NOT_STARTED && submittedCount == 0;
        return new ExamDetailResponse(
                exam.getId(),
                exam.getName(),
                exam.getCourseName(),
                exam.getDurationMinutes(),
                exam.getStartTime(),
                exam.getEndTime(),
                status.name(),
                classes,
                questionDetails,
                totalScore,
                studentCount,
                submittedCount,
                canModify,
                exam.getCreatedAt(),
                exam.getUpdatedAt()
        );
    }

    private SubmissionDetailResponse buildSubmissionDetail(Exam exam, ExamSubmission submission) {
        List<ExamQuestion> examQuestions = loadExamQuestions(exam.getId());
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        Map<Long, ExamAnswer> answerByQuestion = examAnswerMapper.selectList(
                        Wrappers.<ExamAnswer>lambdaQuery().eq(ExamAnswer::getSubmissionId, submission.getId()))
                .stream()
                .collect(Collectors.toMap(ExamAnswer::getQuestionId, Function.identity(), (a, b) -> a));
        List<SubmissionAnswerDetail> details = new ArrayList<>();
        for (ExamQuestion eq : examQuestions) {
            QuestionBrief brief = briefs.get(eq.getQuestionId());
            ExamAnswer answer = answerByQuestion.get(eq.getQuestionId());
            if (brief == null || answer == null) {
                continue;
            }
            boolean pending = isSubjectiveBrief(brief) && answer.getScore() == null;
            details.add(new SubmissionAnswerDetail(
                    answer.getId(),
                    brief.id(),
                    brief.stem(),
                    brief.answerMode(),
                    parseOptions(brief.optionsJson()),
                    answer.getAnswerText(),
                    brief.answer(),
                    brief.analysis(),
                    answer.getIsCorrect(),
                    answer.getScore(),
                    nz(eq.getScore()),
                    pending
            ));
        }
        UserAccountInfo info = userAccountFacade.findUserById(submission.getStudentId());
        return new SubmissionDetailResponse(
                submission.getId(),
                exam.getId(),
                exam.getName(),
                submission.getStudentId(),
                studentNoOf(info),
                studentNameOf(info),
                submission.getStatus(),
                nz(submission.getObjectiveScore()),
                nz(submission.getSubjectiveScore()),
                nz(submission.getTotalScore()),
                submission.getSubmittedAt(),
                submission.getGradedAt(),
                details
        );
    }

    private ExamResultResponse buildResult(Exam exam, ExamSubmission submission) {
        List<ExamQuestion> examQuestions = loadExamQuestions(exam.getId());
        Map<Long, QuestionBrief> briefs = loadQuestionBriefs(examQuestions);
        Map<Long, ExamAnswer> answerByQuestion = examAnswerMapper.selectList(
                        Wrappers.<ExamAnswer>lambdaQuery().eq(ExamAnswer::getSubmissionId, submission.getId()))
                .stream()
                .collect(Collectors.toMap(ExamAnswer::getQuestionId, Function.identity(), (a, b) -> a));
        boolean graded = SubmissionStatus.GRADED.name().equals(submission.getStatus());
        BigDecimal fullScore = BigDecimal.ZERO;
        List<ResultAnswerDetail> details = new ArrayList<>();
        for (ExamQuestion eq : examQuestions) {
            QuestionBrief brief = briefs.get(eq.getQuestionId());
            if (brief == null) {
                continue;
            }
            BigDecimal questionFull = nz(eq.getScore());
            fullScore = fullScore.add(questionFull);
            ExamAnswer answer = answerByQuestion.get(eq.getQuestionId());
            boolean pending = isSubjectiveBrief(brief) && (answer == null || answer.getScore() == null);
            details.add(new ResultAnswerDetail(
                    brief.id(),
                    brief.stem(),
                    brief.answerMode(),
                    parseOptions(brief.optionsJson()),
                    answer == null ? null : answer.getAnswerText(),
                    graded ? brief.answer() : null,
                    graded ? brief.analysis() : null,
                    answer == null ? null : answer.getIsCorrect(),
                    answer == null ? null : answer.getScore(),
                    questionFull,
                    pending
            ));
        }
        return new ExamResultResponse(
                exam.getId(),
                exam.getName(),
                exam.getCourseName(),
                fullScore,
                submission.getStatus(),
                nz(submission.getObjectiveScore()),
                nz(submission.getSubjectiveScore()),
                nz(submission.getTotalScore()),
                submission.getSubmittedAt(),
                submission.getGradedAt(),
                details
        );
    }

    private List<ExamQuestion> loadExamQuestions(Long examId) {
        return examQuestionMapper.selectList(Wrappers.<ExamQuestion>lambdaQuery()
                .eq(ExamQuestion::getExamId, examId)
                .orderByAsc(ExamQuestion::getSortOrder)
                .orderByAsc(ExamQuestion::getQuestionId));
    }

    private Map<Long, QuestionBrief> loadQuestionBriefs(Collection<ExamQuestion> examQuestions) {
        if (examQuestions.isEmpty()) {
            return Map.of();
        }
        List<Long> questionIds = examQuestions.stream()
                .map(ExamQuestion::getQuestionId)
                .distinct()
                .collect(Collectors.toList());
        return questionQueryFacade.findQuestions(questionIds).stream()
                .collect(Collectors.toMap(QuestionBrief::id, Function.identity(), (a, b) -> a));
    }

    private Map<Long, ClassBrief> loadClassBriefs(Collection<List<Long>> classIdLists) {
        Set<Long> classIds = classIdLists.stream().flatMap(List::stream).collect(Collectors.toSet());
        if (classIds.isEmpty()) {
            return Map.of();
        }
        return classQueryFacade.findClassBriefs(classIds).stream()
                .collect(Collectors.toMap(ClassBrief::id, Function.identity(), (a, b) -> a));
    }

    private List<ExamOption> parseOptions(String optionsJson) {
        if (!StringUtils.hasText(optionsJson)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(optionsJson, new TypeReference<List<ExamOption>>() {
            });
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "题目选项数据格式异常");
        }
    }

    private ExamStatus parseExamStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        try {
            return ExamStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态参数不合法，只能是 NOT_STARTED / IN_PROGRESS / ENDED");
        }
    }

    private boolean isSubjectiveBrief(QuestionBrief brief) {
        return brief != null && MODE_SUBJECTIVE.equals(brief.answerMode());
    }

    private String normalizeAnswerText(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean isObjectiveCorrect(QuestionBrief brief, String studentText) {
        if (studentText == null) {
            return false;
        }
        String mode = brief.answerMode();
        String expected = brief.answer() == null ? "" : brief.answer().trim();
        if (MODE_SINGLE_CHOICE.equals(mode)) {
            return studentText.trim().equalsIgnoreCase(expected);
        }
        if (MODE_TRUE_FALSE.equals(mode)) {
            return normalizeTrueFalse(studentText).equals(normalizeTrueFalse(expected));
        }
        if (MODE_MULTIPLE_CHOICE.equals(mode)) {
            String studentNorm = normalizeMultiChoice(studentText);
            return !studentNorm.isEmpty() && studentNorm.equals(normalizeMultiChoice(expected));
        }
        if (MODE_FILL_BLANK.equals(mode)) {
            return studentText.trim().equalsIgnoreCase(expected);
        }
        return false;
    }

    private String normalizeTrueFalse(String text) {
        String value = text.trim();
        if ("正确".equals(value) || "对".equals(value)) {
            return "T";
        }
        if ("错误".equals(value) || "错".equals(value)) {
            return "F";
        }
        return value.toUpperCase(Locale.ROOT);
    }

    private String normalizeMultiChoice(String text) {
        TreeSet<String> keys = new TreeSet<>();
        for (String part : text.split("[,，、\\s]+")) {
            String key = part.trim().toUpperCase(Locale.ROOT);
            if (!key.isEmpty()) {
                keys.add(key);
            }
        }
        return String.join(",", keys);
    }

    private String studentNameOf(UserAccountInfo info) {
        if (info == null) {
            return "";
        }
        return StringUtils.hasText(info.realName()) ? info.realName() : info.username();
    }

    private String studentNoOf(UserAccountInfo info) {
        if (info == null) {
            return "";
        }
        return StringUtils.hasText(info.studentNo()) ? info.studentNo() : info.username();
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal percent(int part, int total) {
        if (total <= 0) {
            return null;
        }
        return BigDecimal.valueOf(part)
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(total), SCORE_SCALE, RoundingMode.HALF_UP);
    }

    private static int bucketIndex(BigDecimal total, BigDecimal fullScore) {
        if (fullScore == null || fullScore.signum() <= 0) {
            return 0;
        }
        BigDecimal pct = total.multiply(HUNDRED).divide(fullScore, 4, RoundingMode.HALF_UP);
        if (pct.compareTo(BigDecimal.valueOf(60)) < 0) {
            return 0;
        }
        if (pct.compareTo(BigDecimal.valueOf(70)) < 0) {
            return 1;
        }
        if (pct.compareTo(BigDecimal.valueOf(80)) < 0) {
            return 2;
        }
        if (pct.compareTo(BigDecimal.valueOf(90)) < 0) {
            return 3;
        }
        return 4;
    }
}
