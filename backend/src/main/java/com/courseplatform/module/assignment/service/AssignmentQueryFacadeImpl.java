package com.courseplatform.module.assignment.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.courseplatform.module.assignment.api.AssignmentBrief;
import com.courseplatform.module.assignment.api.AssignmentQueryFacade;
import com.courseplatform.module.assignment.entity.Assignment;
import com.courseplatform.module.assignment.mapper.AssignmentMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Profile("!shell")
public class AssignmentQueryFacadeImpl implements AssignmentQueryFacade {

    private final AssignmentMapper assignmentMapper;

    public AssignmentQueryFacadeImpl(AssignmentMapper assignmentMapper) {
        this.assignmentMapper = assignmentMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentBrief> findByCourseId(long courseId) {
        // 展示和删除保护共用全量引用，不按班级、提交情况或时间过滤。
        return assignmentMapper.selectList(Wrappers.<Assignment>lambdaQuery()
                        .select(Assignment::getId, Assignment::getTitle, Assignment::getDeadline)
                        .eq(Assignment::getCourseId, courseId)
                        .orderByDesc(Assignment::getDeadline, Assignment::getId))
                .stream()
                .map(item -> new AssignmentBrief(item.getId(), item.getTitle(), item.getDeadline()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCourseIdAndClassId(long courseId, long classId) {
        return assignmentMapper.exists(Wrappers.<Assignment>lambdaQuery()
                .eq(Assignment::getCourseId, courseId)
                .eq(Assignment::getClassId, classId));
    }
}
