package com.courseplatform.module.course.service;

import com.courseplatform.module.assignment.api.AssignmentQueryFacade;
import com.courseplatform.module.course.dto.CourseHistoryItem;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/** 通过作业门面读取课程历史；考试聚合本期不接入。 */
@Component
@Profile("!shell")
class AssignmentCourseHistoryReader implements CourseHistoryReader {

    private final AssignmentQueryFacade assignments;

    AssignmentCourseHistoryReader(AssignmentQueryFacade assignments) {
        this.assignments = assignments;
    }

    @Override
    public History read(long courseId) {
        var items = assignments.findByCourseId(courseId).stream()
                .map(item -> new CourseHistoryItem(item.id(), item.title()))
                .toList();
        return new History(items, List.of());
    }
}
