package com.courseplatform.module.schoolclass.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.courseplatform.module.schoolclass.api.ClassBrief;
import com.courseplatform.module.schoolclass.api.ClassQueryFacade;
import com.courseplatform.module.schoolclass.entity.SchoolClass;
import com.courseplatform.module.schoolclass.mapper.ClassMembershipQueryMapper;
import com.courseplatform.module.schoolclass.mapper.ClassStudentMapper;
import com.courseplatform.module.schoolclass.mapper.SchoolClassMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 班级只读查询端口实现（成员 C 新增，属于 schoolclass 模块）。
 *
 * <p>作用：为 exam 模块提供“学生所在班级”与“班级快照（含学生人数）”两类只读查询。
 * 只使用 schoolclass 自己的 Mapper，仅非 shell profile 加载。</p>
 */
@Service
@Profile("!shell")
public class ClassQueryFacadeImpl implements ClassQueryFacade {

    private final ClassMembershipQueryMapper classMembershipQueryMapper;
    private final SchoolClassMapper schoolClassMapper;
    private final ClassStudentMapper classStudentMapper;

    public ClassQueryFacadeImpl(
            ClassMembershipQueryMapper classMembershipQueryMapper,
            SchoolClassMapper schoolClassMapper,
            ClassStudentMapper classStudentMapper
    ) {
        this.classMembershipQueryMapper = classMembershipQueryMapper;
        this.schoolClassMapper = schoolClassMapper;
        this.classStudentMapper = classStudentMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findClassIdsByStudentId(Long studentId) {
        if (studentId == null) {
            return List.of();
        }
        List<Long> classIds = classMembershipQueryMapper.findClassIdsByStudentId(studentId);
        return classIds == null ? List.of() : classIds;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassBrief> findClassBriefs(Collection<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = classIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        List<SchoolClass> classes = schoolClassMapper.selectList(
                Wrappers.<SchoolClass>lambdaQuery().in(SchoolClass::getId, ids));
        return classes.stream()
                .sorted(Comparator.comparing(SchoolClass::getGrade)
                        .thenComparing(SchoolClass::getMajor)
                        .thenComparing(SchoolClass::getName)
                        .thenComparing(SchoolClass::getId))
                .map(item -> new ClassBrief(
                        item.getId(), item.getName(), item.getGrade(), item.getMajor(),
                        classStudentMapper.countByClassId(item.getId())))
                .toList();
    }
}
