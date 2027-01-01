package com.courseplatform.module.course.service;

import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.course.dto.CourseDetailResponse;
import com.courseplatform.module.course.dto.CourseDraftRequest;
import com.courseplatform.module.course.dto.CourseListItemResponse;

/** 课程管理业务边界（成员 B）。 */
public interface CourseService {

    PageResponse<CourseListItemResponse> listMyCourses(
            PageQuery pageQuery, String keyword, Long operatorId, String operatorRole);

    CourseDetailResponse getMyCourse(long courseId, Long operatorId, String operatorRole);

    CourseDetailResponse updateDraft(long courseId, CourseDraftRequest request, Long operatorId, String operatorRole);

    CourseDetailResponse createDraft(CourseDraftRequest request, Long operatorId, String operatorRole);

    CourseListItemResponse changeStatus(long courseId, String targetStatus, Long operatorId, String operatorRole);

    void deleteCourse(long courseId, Long operatorId, String operatorRole);
}
