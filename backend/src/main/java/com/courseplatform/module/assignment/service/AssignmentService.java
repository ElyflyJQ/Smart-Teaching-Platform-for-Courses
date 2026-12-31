package com.courseplatform.module.assignment.service;

import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.assignment.dto.AssignmentDetailResponse;
import com.courseplatform.module.assignment.dto.AssignmentGradeRequest;
import com.courseplatform.module.assignment.dto.AssignmentListItemResponse;
import com.courseplatform.module.assignment.dto.AssignmentOptionsResponse;
import com.courseplatform.module.assignment.dto.AssignmentRosterItemResponse;
import com.courseplatform.module.assignment.dto.AssignmentSaveRequest;
import com.courseplatform.module.assignment.dto.AssignmentSubmissionResponse;
import com.courseplatform.module.assignment.dto.AssignmentSubmitRequest;
import com.courseplatform.module.assignment.enums.AssignmentStatus;
import com.courseplatform.module.assignment.enums.AssignmentSubmissionStatus;
import com.courseplatform.security.LoginUser;

/** 作业业务边界：归属校验、时段判断和事务在实现层完成。 */
public interface AssignmentService {
    PageResponse<AssignmentListItemResponse> list(PageQuery page, Long courseId, Long classId,
            AssignmentStatus status, AssignmentSubmissionStatus submissionStatus, LoginUser operator);

    AssignmentOptionsResponse options(LoginUser operator);

    AssignmentDetailResponse detail(long id, LoginUser operator);

    AssignmentDetailResponse create(AssignmentSaveRequest request, LoginUser teacher);

    AssignmentDetailResponse update(long id, AssignmentSaveRequest request, LoginUser teacher);

    AssignmentSubmissionResponse submit(long id, AssignmentSubmitRequest request, LoginUser student);

    PageResponse<AssignmentRosterItemResponse> roster(long id, PageQuery page, LoginUser teacher);

    AssignmentSubmissionResponse grade(long id, long studentId, AssignmentGradeRequest request, LoginUser teacher);
}
