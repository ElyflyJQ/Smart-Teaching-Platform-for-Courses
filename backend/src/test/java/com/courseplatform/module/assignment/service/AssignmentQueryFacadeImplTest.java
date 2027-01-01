package com.courseplatform.module.assignment.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.courseplatform.module.assignment.api.AssignmentBrief;
import com.courseplatform.module.assignment.mapper.AssignmentMapper;
import com.courseplatform.module.assignment.entity.Assignment;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssignmentQueryFacadeImplTest {

    private static final LocalDateTime DEADLINE = LocalDateTime.of(2027, 1, 10, 18, 0);
    private final AtomicReference<LambdaQueryWrapper<?>> querySent = new AtomicReference<>();
    private List<Assignment> mapperResult = List.of();
    private boolean existsResult;
    private final AssignmentMapper mapper = (AssignmentMapper) Proxy.newProxyInstance(
            AssignmentMapper.class.getClassLoader(), new Class<?>[]{AssignmentMapper.class}, (proxy, method, args) -> {
                return switch (method.getName()) {
                    case "selectList", "exists" -> {
                        querySent.set((LambdaQueryWrapper<?>) args[0]);
                        yield "exists".equals(method.getName()) ? existsResult : mapperResult;
                    }
                    default -> throw new AssertionError("Unexpected assignment mapper call: " + method.getName());
                };
            });
    private final AssignmentQueryFacadeImpl facade = new AssignmentQueryFacadeImpl(mapper);

    @BeforeAll
    static void initializeMapperMetadata() {
        // 与课程测试一致：仅注册列映射，不启动数据库。
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "assignment-query-test"),
                Assignment.class);
    }

    @Test
    void readsOnlyRequestedCourseAndPreservesDeadlineOrder() {
        mapperResult = List.of(assignment(8L, "第二次作业", DEADLINE),
                assignment(6L, "第一次作业", DEADLINE.minusDays(1)));

        var result = facade.findByCourseId(101L);

        assertCourseQuery(101L);
        assertEquals(List.of(new AssignmentBrief(8L, "第二次作业", DEADLINE),
                new AssignmentBrief(6L, "第一次作业", DEADLINE.minusDays(1))), result);
    }

    @Test
    void courseWithoutAssignmentsReturnsEmptyList() {
        assertTrue(facade.findByCourseId(202L).isEmpty());
        assertCourseQuery(202L);
    }

    @Test
    void checksAssignmentsUsingBothCourseAndClassOnly() {
        existsResult = true;
        assertTrue(facade.existsByCourseIdAndClassId(101L, 9L));
        assertCourseClassQuery(101L, 9L);

        existsResult = false;
        assertFalse(facade.existsByCourseIdAndClassId(101L, 10L));
        assertCourseClassQuery(101L, 10L);
    }

    private void assertCourseClassQuery(long courseId, long classId) {
        var query = querySent.get();
        String where = query.getExpression().getNormal().getSqlSegment();
        var predicates = Pattern.compile(
                "\\(course_id = #\\{ew\\.paramNameValuePairs\\.(\\w+)} AND class_id = #\\{ew\\.paramNameValuePairs\\.(\\w+)}\\)")
                .matcher(where);
        assertTrue(predicates.matches(), where);
        assertEquals(courseId, query.getParamNameValuePairs().get(predicates.group(1)));
        assertEquals(classId, query.getParamNameValuePairs().get(predicates.group(2)));
    }

    private void assertCourseQuery(long courseId) {
        var query = querySent.get();
        assertEquals("id,title,deadline", query.getSqlSelect());
        String where = query.getExpression().getNormal().getSqlSegment();
        assertTrue(where.matches("\\(course_id = #\\{[^}]+}\\)"), where);
        assertEquals(List.of(courseId), List.copyOf(query.getParamNameValuePairs().values()));
        assertEquals(" ORDER BY deadline DESC,id DESC", query.getExpression().getOrderBy().getSqlSegment());
    }

    private static Assignment assignment(long id, String title, LocalDateTime deadline) {
        var row = new Assignment(101L, 9L, title, "作业要求", deadline.minusDays(2), deadline, 42L);
        row.setId(id);
        return row;
    }
}
