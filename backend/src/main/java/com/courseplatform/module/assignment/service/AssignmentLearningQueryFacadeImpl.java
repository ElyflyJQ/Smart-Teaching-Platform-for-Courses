package com.courseplatform.module.assignment.service;

import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.assignment.api.AssignmentLearningContext;
import com.courseplatform.module.assignment.api.AssignmentLearningQueryFacade;
import com.courseplatform.module.assignment.mapper.AssignmentMapper;
import com.courseplatform.module.assignment.mapper.AssignmentScopeMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!shell")
public class AssignmentLearningQueryFacadeImpl implements AssignmentLearningQueryFacade {
    private final AssignmentMapper assignments;
    private final AssignmentScopeMapper scopes;

    public AssignmentLearningQueryFacadeImpl(AssignmentMapper assignments, AssignmentScopeMapper scopes) {
        this.assignments = assignments;
        this.scopes = scopes;
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentLearningContext requireVisibleForStudent(long assignmentId, long studentId) {
        var item = assignments.selectById(assignmentId);
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "作业不存在");
        }
        // 与作业详情复用同一课班成员校验。
        if (!scopes.studentCanAccess(item.getCourseId(), item.getClassId(), studentId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看该作业");
        }
        return new AssignmentLearningContext(item.getId(), item.getCourseId(),
                item.getTitle(), item.getRequirement(), item.getDeadline());
    }
}
