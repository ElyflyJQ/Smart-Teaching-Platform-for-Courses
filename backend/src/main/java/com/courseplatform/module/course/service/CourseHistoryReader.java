package com.courseplatform.module.course.service;

import com.courseplatform.module.course.dto.CourseHistoryItem;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/** 课程读取下游关联的边界：历史展示和删除保护使用同一个来源。 */
interface CourseHistoryReader {

    History read(long courseId);

    record History(List<CourseHistoryItem> assignments, List<CourseHistoryItem> exams) {

        boolean hasReferences() {
            return !assignments.isEmpty() || !exams.isEmpty();
        }
    }
}

/** 本期没有作业/考试表，不探测表名，也不执行任何跨模块查询。 */
@Component
@Profile("!shell")
class EmptyCourseHistoryReader implements CourseHistoryReader {

    @Override
    public History read(long courseId) {
        return new History(List.of(), List.of());
    }
}
