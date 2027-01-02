package com.courseplatform.module.question.service.impl;

import com.courseplatform.module.knowledge.api.KnowledgeLinks;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.course.api.CourseQueryFacade;
import com.courseplatform.module.question.api.QuestionBrief;
import com.courseplatform.module.question.api.QuestionQueryFacade;
import com.courseplatform.module.question.dto.BatchDeleteRequest;
import com.courseplatform.module.question.dto.BatchDifficultyRequest;
import com.courseplatform.module.question.dto.BatchMoveRequest;
import com.courseplatform.module.question.dto.BatchResultResponse;
import com.courseplatform.module.question.dto.QuestionBankRequest;
import com.courseplatform.module.question.dto.QuestionBankResponse;
import com.courseplatform.module.question.dto.QuestionOption;
import com.courseplatform.module.question.dto.QuestionRequest;
import com.courseplatform.module.question.dto.QuestionResponse;
import com.courseplatform.module.question.dto.QuestionTypeRequest;
import com.courseplatform.module.question.dto.QuestionTypeResponse;
import com.courseplatform.module.question.entity.Question;
import com.courseplatform.module.question.entity.QuestionBank;
import com.courseplatform.module.question.entity.QuestionType;
import com.courseplatform.module.question.enums.AnswerMode;
import com.courseplatform.module.question.enums.Difficulty;
import com.courseplatform.module.question.mapper.QuestionBankMapper;
import com.courseplatform.module.question.mapper.QuestionMapper;
import com.courseplatform.module.question.mapper.QuestionTypeMapper;
import com.courseplatform.module.question.service.QuestionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 题型和题库管理业务实现（成员 C）。
 *
 * <p>实现课程题型、题型下属题库、题目录入编辑与批量操作，同时作为 QuestionQueryFacade
 * 向 exam 模块提供题目只读查询。所有写操作都在事务内，并校验题型/题库/题目归属；
 * 管理员可跨教师管理全部数据，教师仍只能操作本人创建的数据。
 * 仅非 shell profile 加载。</p>
 */
@Service
@Profile("!shell")
public class QuestionServiceImpl implements QuestionService, QuestionQueryFacade {

    /** 判断题的固定选项，答案 T=正确、F=错误。 */
    private static final List<QuestionOption> TRUE_FALSE_OPTIONS = List.of(
            new QuestionOption("T", "正确"),
            new QuestionOption("F", "错误")
    );
    private static final int MAX_OPTIONS = 26;

    private final QuestionTypeMapper questionTypeMapper;
    private final QuestionBankMapper questionBankMapper;
    private final QuestionMapper questionMapper;
    private final ObjectMapper objectMapper;
    @org.springframework.beans.factory.annotation.Autowired
    private KnowledgeLinks knowledge;
    private Long resolveCourse(QuestionTypeRequest request,Long actor,String role) {
        var matches=courses.listVisibleForStaff(actor,role).stream()
                .filter(c->c.name().equals(request.courseName().trim()) &&
                    (request.courseId()==null || c.id().equals(request.courseId()))).toList();
        if(matches.size()!=1) throw new BusinessException(ErrorCode.BAD_REQUEST,"请选择唯一的所属课程");
        return matches.get(0).id();
    }

    private void syncPoints(QuestionType type,Long id,QuestionRequest request) {
        if(request.knowledgeIds()==null) return;
        if(type.getCourseId()==null && !request.knowledgeIds().isEmpty())
            throw new BusinessException(ErrorCode.CONFLICT,"请先编辑题型并绑定课程");
        knowledge.replace(type.getCourseId()==null?0:type.getCourseId(),KnowledgeLinks.Kind.QUESTION,id,request.knowledgeIds());
    }

    private final CourseQueryFacade courses;

    public QuestionServiceImpl(
            QuestionTypeMapper questionTypeMapper,
            QuestionBankMapper questionBankMapper,
            QuestionMapper questionMapper,
            ObjectMapper objectMapper,
            CourseQueryFacade courses
    ) {
        this.questionTypeMapper = questionTypeMapper;
        this.questionBankMapper = questionBankMapper;
        this.questionMapper = questionMapper;
        this.objectMapper = objectMapper;
        this.courses = courses;
    }

    // ==================== 课程选项 ====================

    @Override
    @Transactional(readOnly = true)
    public List<String> listCourses(Long teacherId, String operatorRole) {
        requireManager(teacherId, operatorRole);
        return courses.listVisibleForStaff(teacherId, operatorRole).stream()
                .map(course -> course.name())
                .distinct()
                .sorted()
                .toList();
    }

    // ==================== 题型 ====================

    @Override
    @Transactional(readOnly = true)
    public List<QuestionTypeResponse> listTypes(Long teacherId, String courseName, String keyword,
                                                String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        String course = trimToNull(courseName);
        String kw = trimToNull(keyword);
        var query = Wrappers.<QuestionType>lambdaQuery()
                .eq(!admin, QuestionType::getCreatedBy, teacherId)
                .eq(course != null, QuestionType::getCourseName, course);
        if (kw != null) {
            query.and(wrapper -> wrapper
                    .like(QuestionType::getName, kw)
                    .or().like(QuestionType::getDescription, kw));
        }
        query.orderByAsc(QuestionType::getCourseName)
                .orderByAsc(QuestionType::getId);
        return questionTypeMapper.selectList(query).stream().map(this::toTypeResponse).toList();
    }

    @Override
    @Transactional
    public QuestionTypeResponse createType(Long teacherId, QuestionTypeRequest request, String operatorRole) {
        requireManager(teacherId, operatorRole);
        String course = request.courseName().trim();
        requireVisibleCourseName(course, teacherId, operatorRole);
        String name = request.name().trim();
        requireUniqueTypeName(teacherId, course, name, null);
        QuestionType type = new QuestionType();
        type.setCourseId(resolveCourse(request,teacherId,operatorRole));
        type.setCourseName(course);
        type.setName(name);
        type.setAnswerMode(request.answerMode().name());
        type.setDescription(trimToNull(request.description()));
        type.setCreatedBy(teacherId);
        try {
            questionTypeMapper.insert(type);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "该课程下已存在同名题型");
        }
        return toTypeResponse(questionTypeMapper.selectById(type.getId()));
    }

    @Override
    @Transactional
    public QuestionTypeResponse updateType(Long teacherId, Long typeId, QuestionTypeRequest request,
                                           String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        QuestionType type = requireAccessibleType(teacherId, typeId, admin);
        String course = request.courseName().trim();
        requireVisibleCourseName(course, teacherId, operatorRole);
        String name = request.name().trim();
        requireUniqueTypeName(type.getCreatedBy(), course, name, typeId);
        Long bankCount = questionBankMapper.selectCount(
                Wrappers.<QuestionBank>lambdaQuery().eq(QuestionBank::getQuestionTypeId, typeId));
        Long courseId=resolveCourse(request,teacherId,operatorRole);
        if(bankCount!=null && bankCount>0 && type.getCourseId()!=null && !courseId.equals(type.getCourseId()))
            throw new BusinessException(ErrorCode.CONFLICT,"已有题库，不能更换所属课程");
        type.setCourseId(courseId);
        if (bankCount != null && bankCount > 0 && !type.getAnswerMode().equals(request.answerMode().name())) {
            throw new BusinessException(ErrorCode.CONFLICT, "该题型下已有题库，不能修改作答方式");
        }
        type.setCourseName(course);
        type.setName(name);
        type.setAnswerMode(request.answerMode().name());
        type.setDescription(trimToNull(request.description()));
        try {
            questionTypeMapper.updateById(type);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "该课程下已存在同名题型");
        }
        return toTypeResponse(questionTypeMapper.selectById(typeId));
    }

    @Override
    @Transactional
    public void deleteType(Long teacherId, Long typeId, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        requireAccessibleType(teacherId, typeId, admin);
        Long bankCount = questionBankMapper.selectCount(
                Wrappers.<QuestionBank>lambdaQuery().eq(QuestionBank::getQuestionTypeId, typeId));
        if (bankCount != null && bankCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该题型下还有 " + bankCount + " 个题库，请先删除题库");
        }
        questionTypeMapper.deleteById(typeId);
    }

    // ==================== 题库 ====================

    @Override
    @Transactional(readOnly = true)
    public List<QuestionBankResponse> listBanks(Long teacherId, Long typeId, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        QuestionType type = requireAccessibleType(teacherId, typeId, admin);
        List<QuestionBank> banks = questionBankMapper.selectList(Wrappers.<QuestionBank>lambdaQuery()
                .eq(QuestionBank::getQuestionTypeId, typeId)
                .orderByAsc(QuestionBank::getId));
        return banks.stream().map(bank -> toBankResponse(bank, type)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionBankResponse> listBankOptions(Long teacherId, String courseName, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        String course = trimToNull(courseName);
        List<QuestionType> types = questionTypeMapper.selectList(Wrappers.<QuestionType>lambdaQuery()
                .eq(!admin, QuestionType::getCreatedBy, teacherId)
                .eq(course != null, QuestionType::getCourseName, course)
                .orderByAsc(QuestionType::getCourseName)
                .orderByAsc(QuestionType::getId));
        if (types.isEmpty()) {
            return List.of();
        }
        Map<Long, QuestionType> typeMap = types.stream()
                .collect(Collectors.toMap(QuestionType::getId, Function.identity()));
        List<QuestionBank> banks = questionBankMapper.selectList(Wrappers.<QuestionBank>lambdaQuery()
                .in(QuestionBank::getQuestionTypeId, typeMap.keySet())
                .orderByAsc(QuestionBank::getQuestionTypeId)
                .orderByAsc(QuestionBank::getId));
        return banks.stream()
                .map(bank -> toBankResponse(bank, typeMap.get(bank.getQuestionTypeId())))
                .toList();
    }

    @Override
    @Transactional
    public QuestionBankResponse createBank(Long teacherId, Long typeId, QuestionBankRequest request,
                                           String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        QuestionType type = requireAccessibleType(teacherId, typeId, admin);
        String name = request.name().trim();
        requireUniqueBankName(typeId, name, null);
        QuestionBank bank = new QuestionBank();
        bank.setQuestionTypeId(typeId);
        bank.setName(name);
        bank.setDescription(trimToNull(request.description()));
        // 管理员代管已有题型时，新题库归属题型创建者，教师侧仍可继续维护。
        bank.setCreatedBy(admin ? type.getCreatedBy() : teacherId);
        try {
            questionBankMapper.insert(bank);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "该题型下已存在同名题库");
        }
        return toBankResponse(questionBankMapper.selectById(bank.getId()), type);
    }

    @Override
    @Transactional
    public QuestionBankResponse updateBank(Long teacherId, Long bankId, QuestionBankRequest request,
                                           String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        QuestionBank bank = requireAccessibleBank(teacherId, bankId, admin);
        QuestionType type = requireAccessibleType(teacherId, bank.getQuestionTypeId(), admin);
        String name = request.name().trim();
        requireUniqueBankName(bank.getQuestionTypeId(), name, bankId);
        bank.setName(name);
        bank.setDescription(trimToNull(request.description()));
        try {
            questionBankMapper.updateById(bank);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "该题型下已存在同名题库");
        }
        return toBankResponse(questionBankMapper.selectById(bankId), type);
    }

    @Override
    @Transactional
    public void deleteBank(Long teacherId, Long bankId, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        requireAccessibleBank(teacherId, bankId, admin);
        Long questionCount = questionMapper.selectCount(
                Wrappers.<Question>lambdaQuery().eq(Question::getBankId, bankId));
        if (questionCount != null && questionCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该题库下还有 " + questionCount + " 道题目，请先删除或移动题目");
        }
        questionBankMapper.deleteById(bankId);
    }

    // ==================== 题目 ====================

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QuestionResponse> listQuestions(
            Long teacherId, Long bankId, String difficulty, String keyword, long page, long size,
            String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        Difficulty diff = parseDifficulty(difficulty);
        PageQuery pageQuery = new PageQuery(page, size);
        var query = Wrappers.<Question>lambdaQuery();
        if (bankId != null) {
            requireAccessibleBank(teacherId, bankId, admin);
            query.eq(Question::getBankId, bankId);
        } else if (!admin) {
            query.eq(Question::getCreatedBy, teacherId);
        }
        if (diff != null) {
            query.eq(Question::getDifficulty, diff.name());
        }
        String kw = trimToNull(keyword);
        query.like(kw != null, Question::getStem, kw);
        query.orderByDesc(Question::getCreatedAt).orderByDesc(Question::getId);
        Page<Question> result = questionMapper.selectPage(new Page<>(pageQuery.page(), pageQuery.size()), query);
        return PageResponse.of(toResponses(result.getRecords()), result.getTotal(), pageQuery.page(), pageQuery.size());
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionResponse getQuestion(Long teacherId, Long questionId, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        return toResponses(List.of(requireAccessibleQuestion(teacherId, questionId, admin))).get(0);
    }

    @Override
    @Transactional
    public QuestionResponse createQuestion(Long teacherId, QuestionRequest request, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        QuestionBank bank = requireAccessibleBank(teacherId, request.bankId(), admin);
        QuestionType type = requireAccessibleType(teacherId, bank.getQuestionTypeId(), admin);
        PreparedQuestion prepared = prepareAnswer(AnswerMode.valueOf(type.getAnswerMode()), request);
        Question question = new Question();
        question.setBankId(bank.getId());
        question.setStem(request.stem().trim());
        question.setOptionsJson(prepared.optionsJson());
        question.setAnswer(prepared.answer());
        question.setAnalysis(trimToNull(request.analysis()));
        question.setDifficulty(request.difficulty().name());
        // 题目归属所在题库的创建者；管理员代管时与题库保持同一归属。
        question.setCreatedBy(bank.getCreatedBy());
        questionMapper.insert(question);
        syncPoints(type,question.getId(),request);
        return toQuestionResponse(questionMapper.selectById(question.getId()), bank, type);
    }

    @Override
    @Transactional
    public QuestionResponse updateQuestion(Long teacherId, Long questionId, QuestionRequest request,
                                           String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        Question question = requireAccessibleQuestion(teacherId, questionId, admin);
        if(!Objects.equals(question.getBankId(),request.bankId()))
            throw new BusinessException(ErrorCode.CONFLICT,"请使用批量移动功能调整题库");
        QuestionBank bank = requireAccessibleBank(teacherId, request.bankId(), admin);
        QuestionType type = requireAccessibleType(teacherId, bank.getQuestionTypeId(), admin);
        PreparedQuestion prepared = prepareAnswer(AnswerMode.valueOf(type.getAnswerMode()), request);
        question.setBankId(bank.getId());
        question.setStem(request.stem().trim());
        question.setOptionsJson(prepared.optionsJson());
        question.setAnswer(prepared.answer());
        question.setAnalysis(trimToNull(request.analysis()));
        question.setDifficulty(request.difficulty().name());
        // 管理员把题目改到其他教师的题库时，归属随目标题库转移。
        question.setCreatedBy(bank.getCreatedBy());
        questionMapper.updateById(question);
        syncPoints(type,question.getId(),request);
        return toQuestionResponse(questionMapper.selectById(questionId), bank, type);
    }

    @Override
    @Transactional
    public void deleteQuestion(Long teacherId, Long questionId, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        requireAccessibleQuestion(teacherId, questionId, admin);
        try {
            questionMapper.deleteById(questionId);
            knowledge.replace(0,KnowledgeLinks.Kind.QUESTION,questionId,java.util.Set.of());
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "该题目已被考试引用，不能删除");
        }
    }

    @Override
    @Transactional
    public BatchResultResponse batchDelete(Long teacherId, BatchDeleteRequest request, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        List<Question> questions = requireAccessibleQuestions(teacherId, request.ids(), admin);
        try {
            for (Question question : questions) {
                questionMapper.deleteById(question.getId());
                knowledge.replace(0,KnowledgeLinks.Kind.QUESTION,question.getId(),java.util.Set.of());
            }
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "选中的题目中有已被考试引用的，无法删除");
        }
        return new BatchResultResponse(questions.size());
    }

    @Override
    @Transactional
    public BatchResultResponse batchMove(Long teacherId, BatchMoveRequest request, String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        List<Question> questions = requireAccessibleQuestions(teacherId, request.ids(), admin);
        QuestionBank targetBank = requireAccessibleBank(teacherId, request.targetBankId(), admin);
        QuestionType targetType = requireAccessibleType(teacherId, targetBank.getQuestionTypeId(), admin);
        String targetMode = targetType.getAnswerMode();

        Map<Long, QuestionBank> currentBanks = loadBanks(questions);
        Map<Long, QuestionType> currentTypes = loadTypes(currentBanks.values());
        for (Question question : questions) {
            QuestionBank currentBank = currentBanks.get(question.getBankId());
            QuestionType currentType = currentBank == null ? null : currentTypes.get(currentBank.getQuestionTypeId());
            if(currentType!=null && !Objects.equals(currentType.getCourseId(),targetType.getCourseId()))
                throw new BusinessException(ErrorCode.CONFLICT,"不能跨课程移动题目");
            if (currentType == null || !Objects.equals(currentType.getAnswerMode(), targetMode)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "只能移动到作答方式相同的题库，请检查所选题目");
            }
        }
        List<Long> ids = questions.stream().map(Question::getId).toList();
        questionMapper.update(null, Wrappers.<Question>lambdaUpdate()
                .in(Question::getId, ids)
                .set(Question::getBankId, targetBank.getId())
                .set(Question::getCreatedBy, targetBank.getCreatedBy()));
        return new BatchResultResponse(ids.size());
    }

    @Override
    @Transactional
    public BatchResultResponse batchDifficulty(Long teacherId, BatchDifficultyRequest request,
                                               String operatorRole) {
        boolean admin = requireManager(teacherId, operatorRole);
        List<Question> questions = requireAccessibleQuestions(teacherId, request.ids(), admin);
        List<Long> ids = questions.stream().map(Question::getId).toList();
        questionMapper.update(null, Wrappers.<Question>lambdaUpdate()
                .in(Question::getId, ids)
                .set(Question::getDifficulty, request.difficulty().name()));
        return new BatchResultResponse(ids.size());
    }

    // ==================== QuestionQueryFacade ====================

    @Override
    @Transactional(readOnly = true)
    public List<QuestionBrief> findQuestions(Collection<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = questionIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Question> questions = questionMapper.selectBatchIds(ids);
        if (questions.isEmpty()) {
            return List.of();
        }
        Map<Long, QuestionBank> banks = loadBanks(questions);
        Map<Long, QuestionType> types = loadTypes(banks.values());
        List<QuestionBrief> result = new ArrayList<>();
        for (Question question : questions) {
            QuestionBank bank = banks.get(question.getBankId());
            QuestionType type = bank == null ? null : types.get(bank.getQuestionTypeId());
            result.add(new QuestionBrief(
                    question.getId(),
                    question.getBankId(),
                    bank == null ? null : bank.getName(),
                    type == null ? null : type.getId(),
                    type == null ? null : type.getName(),
                    type == null ? null : type.getCourseName(),
                    type == null ? null : type.getAnswerMode(),
                    question.getStem(),
                    question.getOptionsJson(),
                    question.getAnswer(),
                    question.getAnalysis(),
                    question.getDifficulty(),
                    question.getCreatedBy()
            ));
        }
        return result;
    }

    // ==================== 内部辅助 ====================

    private QuestionType requireAccessibleType(Long teacherId, Long typeId, boolean admin) {
        QuestionType type = typeId == null ? null : questionTypeMapper.selectById(typeId);
        if (type == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题型不存在");
        }
        if (!admin && !Objects.equals(type.getCreatedBy(), teacherId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己创建的题型");
        }
        return type;
    }

    private QuestionBank requireAccessibleBank(Long teacherId, Long bankId, boolean admin) {
        QuestionBank bank = bankId == null ? null : questionBankMapper.selectById(bankId);
        if (bank == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题库不存在");
        }
        if (!admin && !Objects.equals(bank.getCreatedBy(), teacherId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己创建的题库");
        }
        return bank;
    }

    private Question requireAccessibleQuestion(Long teacherId, Long questionId, boolean admin) {
        Question question = questionId == null ? null : questionMapper.selectById(questionId);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }
        if (!admin && !Objects.equals(question.getCreatedBy(), teacherId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己创建的题目");
        }
        return question;
    }

    private List<Question> requireAccessibleQuestions(Long teacherId, List<Long> ids, boolean admin) {
        List<Long> distinct = ids.stream().distinct().toList();
        List<Question> questions = questionMapper.selectBatchIds(distinct);
        if (questions.size() != distinct.size()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "部分题目不存在或已被删除");
        }
        for (Question question : questions) {
            if (!admin && !Objects.equals(question.getCreatedBy(), teacherId)) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己创建的题目");
            }
        }
        return questions;
    }

    private void requireUniqueTypeName(Long teacherId, String courseName, String name, Long excludeId) {
        var query = Wrappers.<QuestionType>lambdaQuery()
                .eq(QuestionType::getCreatedBy, teacherId)
                .eq(QuestionType::getCourseName, courseName)
                .eq(QuestionType::getName, name)
                .ne(excludeId != null, QuestionType::getId, excludeId);
        Long count = questionTypeMapper.selectCount(query);
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该课程下已存在同名题型");
        }
    }

    private void requireUniqueBankName(Long typeId, String name, Long excludeId) {
        var query = Wrappers.<QuestionBank>lambdaQuery()
                .eq(QuestionBank::getQuestionTypeId, typeId)
                .eq(QuestionBank::getName, name)
                .ne(excludeId != null, QuestionBank::getId, excludeId);
        Long count = questionBankMapper.selectCount(query);
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该题型下已存在同名题库");
        }
    }

    private Difficulty parseDifficulty(String difficulty) {
        String value = trimToNull(difficulty);
        if (value == null) {
            return null;
        }
        try {
            return Difficulty.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "难度参数不合法，只能是 EASY / MEDIUM / HARD");
        }
    }

    private Map<Long, QuestionBank> loadBanks(List<Question> questions) {
        Set<Long> bankIds = questions.stream().map(Question::getBankId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (bankIds.isEmpty()) {
            return Map.of();
        }
        return questionBankMapper.selectBatchIds(bankIds).stream()
                .collect(Collectors.toMap(QuestionBank::getId, Function.identity()));
    }

    private Map<Long, QuestionType> loadTypes(Collection<QuestionBank> banks) {
        Set<Long> typeIds = banks.stream().map(QuestionBank::getQuestionTypeId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (typeIds.isEmpty()) {
            return Map.of();
        }
        return questionTypeMapper.selectBatchIds(typeIds).stream()
                .collect(Collectors.toMap(QuestionType::getId, Function.identity()));
    }

    private List<QuestionResponse> toResponses(List<Question> questions) {
        if (questions.isEmpty()) {
            return List.of();
        }
        Map<Long, QuestionBank> banks = loadBanks(questions);
        Map<Long, QuestionType> types = loadTypes(banks.values());
        return questions.stream().map(question -> {
            QuestionBank bank = banks.get(question.getBankId());
            QuestionType type = bank == null ? null : types.get(bank.getQuestionTypeId());
            return toQuestionResponse(question, bank, type);
        }).toList();
    }

    private QuestionTypeResponse toTypeResponse(QuestionType type) {
        List<QuestionBank> banks = questionBankMapper.selectList(Wrappers.<QuestionBank>lambdaQuery()
                .eq(QuestionBank::getQuestionTypeId, type.getId()));
        long questionCount = 0;
        if (!banks.isEmpty()) {
            List<Long> bankIds = banks.stream().map(QuestionBank::getId).toList();
            Long count = questionMapper.selectCount(Wrappers.<Question>lambdaQuery().in(Question::getBankId, bankIds));
            questionCount = count == null ? 0 : count;
        }
        return new QuestionTypeResponse(
                type.getId(), type.getCourseName(), type.getCourseId(), type.getName(),
                AnswerMode.valueOf(type.getAnswerMode()), type.getDescription(),
                banks.size(), questionCount, type.getCreatedAt(), type.getUpdatedAt()
        );
    }

    private QuestionBankResponse toBankResponse(QuestionBank bank, QuestionType type) {
        Long count = questionMapper.selectCount(
                Wrappers.<Question>lambdaQuery().eq(Question::getBankId, bank.getId()));
        return new QuestionBankResponse(
                bank.getId(),
                bank.getQuestionTypeId(),
                type == null ? null : type.getName(),
                type == null ? null : type.getCourseName(),
                type == null ? null : type.getCourseId(),
                type == null ? null : AnswerMode.valueOf(type.getAnswerMode()),
                bank.getName(),
                bank.getDescription(),
                count == null ? 0 : count,
                bank.getCreatedAt(),
                bank.getUpdatedAt()
        );
    }

    private QuestionResponse toQuestionResponse(Question question, QuestionBank bank, QuestionType type) {
        return new QuestionResponse(
                question.getId(),
                question.getBankId(),
                bank == null ? null : bank.getName(),
                type == null ? null : type.getId(),
                type == null ? null : type.getName(),
                type == null ? null : type.getCourseName(),
                type == null ? null : type.getCourseId(),
                knowledge.ids(KnowledgeLinks.Kind.QUESTION,question.getId()),
                type == null ? null : AnswerMode.valueOf(type.getAnswerMode()),
                question.getStem(),
                readOptions(question.getOptionsJson()),
                question.getAnswer(),
                question.getAnalysis(),
                Difficulty.valueOf(question.getDifficulty()),
                question.getCreatedAt(),
                question.getUpdatedAt()
        );
    }

    private PreparedQuestion prepareAnswer(AnswerMode mode, QuestionRequest request) {
        String answer = request.answer().trim();
        return switch (mode) {
            case SINGLE_CHOICE -> {
                List<QuestionOption> options = normalizeChoiceOptions(request.options());
                String value = answer.toUpperCase(Locale.ROOT);
                boolean found = options.stream().anyMatch(option -> option.key().equals(value));
                if (!found) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "单选题答案必须是某个选项的编号");
                }
                yield new PreparedQuestion(writeOptions(options), value);
            }
            case MULTIPLE_CHOICE -> {
                List<QuestionOption> options = normalizeChoiceOptions(request.options());
                Set<String> keys = options.stream().map(QuestionOption::key).collect(Collectors.toSet());
                TreeSet<String> picked = new TreeSet<>();
                for (String part : answer.split("[,，]")) {
                    String key = part.trim().toUpperCase(Locale.ROOT);
                    if (key.isEmpty()) {
                        continue;
                    }
                    if (!keys.contains(key)) {
                        throw new BusinessException(ErrorCode.BAD_REQUEST, "多选题答案包含不存在的选项编号：" + key);
                    }
                    picked.add(key);
                }
                if (picked.isEmpty()) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "请至少选择一个多选题答案");
                }
                yield new PreparedQuestion(writeOptions(options), String.join(",", picked));
            }
            case TRUE_FALSE -> {
                String value = answer.toUpperCase(Locale.ROOT);
                if (!"T".equals(value) && !"F".equals(value)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "判断题答案只能是 T（正确）或 F（错误）");
                }
                yield new PreparedQuestion(writeOptions(TRUE_FALSE_OPTIONS), value);
            }
            case FILL_BLANK, SUBJECTIVE -> new PreparedQuestion(null, answer);
        };
    }

    private List<QuestionOption> normalizeChoiceOptions(List<QuestionOption> options) {
        if (options == null || options.size() < 2) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "选择题至少需要两个选项");
        }
        if (options.size() > MAX_OPTIONS) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "选择题选项不能超过 " + MAX_OPTIONS + " 个");
        }
        List<QuestionOption> normalized = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (QuestionOption option : options) {
            String key = option.key().trim().toUpperCase(Locale.ROOT);
            String content = option.content().trim();
            if (key.isEmpty() || content.isEmpty()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "选项编号和选项内容不能为空");
            }
            if (!keys.add(key)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "选项编号不能重复：" + key);
            }
            normalized.add(new QuestionOption(key, content));
        }
        return normalized;
    }

    private String writeOptions(List<QuestionOption> options) {
        try {
            return objectMapper.writeValueAsString(options);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("选项序列化失败", ex);
        }
    }

    private List<QuestionOption> readOptions(String optionsJson) {
        if (!StringUtils.hasText(optionsJson)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(optionsJson, new TypeReference<List<QuestionOption>>() {
            });
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("选项数据解析失败", ex);
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void requireVisibleCourseName(String courseName, Long operatorId, String operatorRole) {
        boolean visible = courses.listVisibleForStaff(operatorId, operatorRole).stream()
                .anyMatch(course -> course.name().equals(courseName));
        if (!visible) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "所属课程不存在或当前账号无权使用");
        }
    }

    private boolean requireManager(Long operatorId, String operatorRole) {
        if (operatorId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!"TEACHER".equals(operatorRole) && !"ADMIN".equals(operatorRole)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅教师或管理员可管理题型和题库");
        }
        return "ADMIN".equals(operatorRole);
    }

    /** 按作答方式规范化后的题干选项与答案。 */
    private record PreparedQuestion(String optionsJson, String answer) {
    }
}
