package com.courseplatform.module.ai.service;

import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.ai.client.LlmClient;
import com.courseplatform.module.ai.client.OpenAiCompatibleClient;
import com.courseplatform.module.ai.config.AiModelProperties;
import com.courseplatform.module.ai.dto.AiConversationRequest;
import com.courseplatform.module.ai.dto.AiSendMessageRequest;
import com.courseplatform.module.ai.entity.AiConversation;
import com.courseplatform.module.ai.entity.AiMessage;
import com.courseplatform.module.ai.mapper.AiConversationMapper;
import com.courseplatform.module.ai.mapper.AiMessageMapper;
import com.courseplatform.module.assignment.api.AssignmentLearningContext;
import com.courseplatform.module.assignment.api.AssignmentLearningQueryFacade;
import com.courseplatform.module.course.api.CourseLearningContext;
import com.courseplatform.module.course.api.CourseQueryFacade;
import com.courseplatform.security.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;

class AiServiceImplTest {
    private static final LoginUser STUDENT = new LoginUser(11L, "student", "STUDENT");
    private static final LoginUser OTHER = new LoginUser(12L, "other", "STUDENT");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 31, 12, 0);
    private static final long COURSE = 61L;
    private static final long ASSIGNMENT = 71L;

    // 沿用课程/作业单测的 JDK 代理风格；真实事务和 SQL 另用 MySQL 联调。
    private final Map<Long, AiConversation> rows = new LinkedHashMap<>();
    private final List<AiMessage> stored = new ArrayList<>();
    private final List<List<LlmClient.Message>> prompts = new ArrayList<>();
    private boolean courseVisible = true;
    private boolean assignmentVisible = true;
    private boolean rejectRevision;
    private boolean rejectAssistantInsert;
    private int writesStarted;
    private int commits;
    private int rollbacks;
    private final AiConversationMapper conversations = stub(AiConversationMapper.class, (method, args) -> switch (method) {
        case "findOwned" -> findOwned((long) args[0], (long) args[1]);
        case "countOwned" -> rows.values().stream().filter(r -> r.getUserId().equals(args[0])).count();
        case "listOwned" -> rows.values().stream().filter(r -> r.getUserId().equals(args[0]))
                .skip((long) args[1]).limit((long) args[2]).toList();
        case "insert" -> {
            var row = (AiConversation) args[0];
            row.setId(50L + rows.size());
            rows.put(row.getId(), row);
            yield 1;
        }
        case "advance" -> {
            var row = findOwned((long) args[0], (long) args[1]);
            if (rejectRevision || row == null || row.getRevision() != (long) args[2]) yield 0;
            ReflectionTestUtils.setField(row, "revision", row.getRevision() + 1);
            ReflectionTestUtils.setField(row, "updatedAt", args[3]);
            yield 1;
        }
        default -> throw new AssertionError(method);
    });
    private final AiMessageMapper messages = stub(AiMessageMapper.class, (method, args) -> switch (method) {
        case "listOwned" -> forOwner((long) args[0], (long) args[1]);
        case "recentOwned" -> forOwner((long) args[0], (long) args[1]).stream()
                .sorted(Comparator.comparing(AiMessage::getId).reversed()).limit((int) args[2]).toList();
        case "insert" -> {
            var item = (AiMessage) args[0];
            if (rejectAssistantInsert && "assistant".equals(item.getRole())) yield 0;
            ReflectionTestUtils.setField(item, "id", 1L + stored.size());
            stored.add(item);
            yield 1;
        }
        default -> throw new AssertionError(method);
    });
    private final AssignmentLearningQueryFacade assignments = (id, student) -> {
        if (id != ASSIGNMENT) throw new BusinessException(ErrorCode.NOT_FOUND);
        if (!assignmentVisible || student != STUDENT.userId()) throw new BusinessException(ErrorCode.FORBIDDEN);
        return new AssignmentLearningContext(id, COURSE, "事务作业", "说明隔离与回滚", NOW);
    };
    private final CourseQueryFacade courses = (id, student) -> {
        if (id != COURSE) throw new BusinessException(ErrorCode.NOT_FOUND);
        if (!courseVisible || student != STUDENT.userId()) throw new BusinessException(ErrorCode.FORBIDDEN);
        return new CourseLearningContext(id, "数据库");
    };
    private final LlmClient model = prompt -> {
        assertEquals(writesStarted, commits + rollbacks, "模型调用不占用写事务");
        prompts.add(prompt);
        return "先复习原子性";
    };
    private final PlatformTransactionManager manager = stub(PlatformTransactionManager.class, (method, args) ->
            switch (method) {
                case "getTransaction" -> {
                    writesStarted++;
                    yield new SimpleTransactionStatus();
                }
                case "commit" -> { commits++; yield null; }
                case "rollback" -> { rollbacks++; yield null; }
                default -> throw new AssertionError(method);
            });
    private final AiLearningContextResolver resolver = new AiLearningContextResolver(assignments, courses);
    private final TransactionTemplate transactions = new TransactionTemplate(manager);
    private final AiModelProperties aiConfig = new AiModelProperties(null, null, null, 0, 0, 0, 0);
    private final AiService service = new AiServiceImpl(conversations, messages, resolver, model, transactions, aiConfig);

    @Test
    void createsEmptyConversationOwnedByCurrentStudent() {
        var created = service.create(new AiConversationRequest(COURSE, null, "  学习笔记  "), STUDENT);

        assertEquals("学习笔记", created.conversation().title());
        assertEquals(COURSE, created.conversation().courseId());
        assertEquals(STUDENT.userId(), rows.get(created.conversation().id()).getUserId());
        assertTrue(created.messages().isEmpty());
        assertTrue(prompts.isEmpty());
    }

    @Test
    void listDetailAndSendNeverReadAnotherStudentsMessages() {
        long id = newConversation();
        service.send(id, new AiSendMessageRequest("本人消息"), STUDENT);

        assertEquals(1, service.list(PageQuery.defaults(), STUDENT).total());
        assertEquals(0, service.list(PageQuery.defaults(), OTHER).total());
        assertEquals("本人消息", service.detail(id, STUDENT).messages().get(0).content());
        assertEquals(ErrorCode.NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.detail(id, OTHER)).getErrorCode());
        assertEquals(ErrorCode.NOT_FOUND, assertThrows(BusinessException.class,
                () -> service.send(id, new AiSendMessageRequest("越权发送"), OTHER)).getErrorCode());
        assertEquals(1, prompts.size());
        assertEquals(2, stored.size());
    }

    @Test
    void sendingUsesOwnedHistoryAndSavesExactlyTwoMessagesPerTurn() {
        long id = newConversation();
        service.send(id, new AiSendMessageRequest("  早先问题  "), STUDENT);
        var latest = service.send(id, new AiSendMessageRequest("复习事务"), STUDENT);

        var prompt = prompts.get(1);
        assertEquals(List.of("system", "user", "assistant", "user"),
                prompt.stream().map(LlmClient.Message::role).toList());
        assertEquals("早先问题", prompt.get(1).content());
        assertTrue(prompt.get(3).content().contains("复习事务"));
        assertEquals(List.of("早先问题", "先复习原子性", "复习事务", "先复习原子性"),
                latest.messages().stream().map(m -> m.content()).toList());
        assertEquals(2, commits);
    }

    @Test
    void analysisIncludesAuthorizedAssignmentAndStoresSnapshot() {
        var detail = service.analyze(ASSIGNMENT, STUDENT);

        var prompt = prompts.get(0);
        assertEquals(2, prompt.size());
        assertTrue(prompt.get(1).content().contains("标题：事务作业"));
        assertTrue(prompt.get(1).content().contains("说明隔离与回滚"));
        assertTrue(prompt.get(1).content().contains("解题思路"));
        assertEquals(ASSIGNMENT, detail.conversation().assignmentId());
        assertEquals("事务作业", detail.conversation().assignmentTitle());
        assertEquals(List.of("user", "assistant"), stored.stream().map(AiMessage::getRole).toList());
        assertTrue(stored.get(0).getAssignmentSnapshot().contains("说明隔离与回滚"));
        assertNull(stored.get(1).getAssignmentSnapshot());
    }

    @Test
    void rejectsTeachersAndUnavailableCourseOrAssignmentBeforeCallingModel() {
        courseVisible = false;
        assignmentVisible = false;
        var teacher = new LoginUser(13L, "teacher", "TEACHER");
        assertEquals(ErrorCode.FORBIDDEN,
                assertThrows(BusinessException.class, () -> service.list(PageQuery.defaults(), teacher)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.create(new AiConversationRequest(COURSE, null, null), STUDENT)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN,
                assertThrows(BusinessException.class, () -> service.analyze(ASSIGNMENT, STUDENT)).getErrorCode());
        assertEquals(ErrorCode.NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.analyze(999L, STUDENT)).getErrorCode());
        assertTrue(prompts.isEmpty());
        assertTrue(rows.isEmpty());
    }

    @Test
    void revokedAccessHidesAssignmentAndPreventsReadingExistingChat() {
        var started = service.analyze(ASSIGNMENT, STUDENT);
        assignmentVisible = false;

        var summary = service.list(PageQuery.defaults(), STUDENT).items().get(0);
        assertEquals("关联内容已不可访问", summary.title());
        assertNull(summary.assignmentTitle());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.detail(started.conversation().id(), STUDENT)).getErrorCode());
    }

    @Test
    void modelWithoutConfigFailsWithoutSavingMessageOrChangingRevision() {
        long id = newConversation();
        var unconfigured = new OpenAiCompatibleClient(new AiModelProperties("", "", "", 0, 0, 0, 0), new ObjectMapper());
        var localService = new AiServiceImpl(conversations, messages, resolver, unconfigured, transactions, aiConfig);

        var error = assertThrows(BusinessException.class,
                () -> localService.send(id, new AiSendMessageRequest("课程问题"), STUDENT));

        assertEquals(ErrorCode.AI_UNAVAILABLE, error.getErrorCode());
        assertTrue(error.getMessage().contains("尚未配置"));
        assertTrue(stored.isEmpty());
        assertEquals(0, writesStarted);
    }

    @Test
    void staleModelReplyAndPartialPairNeverCommit() {
        long id = newConversation();
        var input = new AiSendMessageRequest("解释事务");
        rejectRevision = true;
        assertEquals(ErrorCode.CONFLICT,
                assertThrows(BusinessException.class, () -> service.send(id, input, STUDENT)).getErrorCode());
        assertTrue(stored.isEmpty());

        rejectRevision = false;
        rejectAssistantInsert = true;
        assertEquals(ErrorCode.INTERNAL_ERROR,
                assertThrows(BusinessException.class, () -> service.send(id, input, STUDENT)).getErrorCode());
        assertEquals(2, rollbacks);
        assertEquals(0, commits);
    }

    private long newConversation() {
        return service.create(new AiConversationRequest(null, null, null), STUDENT).conversation().id();
    }

    private AiConversation findOwned(long id, long studentId) {
        var row = rows.get(id);
        return row != null && row.getUserId() == studentId ? row : null;
    }

    private List<AiMessage> forOwner(long id, long studentId) {
        if (findOwned(id, studentId) == null) throw new AssertionError("读取了非本人消息");
        return stored.stream().filter(item -> item.getConversationId() == id).toList();
    }

    private static <T> T stub(Class<T> type, BiFunction<String, Object[], Object> handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> handler.apply(method.getName(), args)));
    }
}
