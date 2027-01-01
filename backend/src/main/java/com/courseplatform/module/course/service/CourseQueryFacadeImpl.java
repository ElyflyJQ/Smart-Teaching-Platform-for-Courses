package com.courseplatform.module.course.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.course.api.CourseLearningContext;
import com.courseplatform.module.course.api.CourseQueryFacade;
import com.courseplatform.module.course.entity.Course;
import com.courseplatform.module.course.mapper.CourseClassMapper;
import com.courseplatform.module.course.mapper.CourseMapper;
import com.courseplatform.module.schoolclass.api.ClassQueryFacade;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

@Service
@Profile("!shell")
public class CourseQueryFacadeImpl implements CourseQueryFacade {
    private final CourseMapper courses;
    private final CourseClassMapper courseClasses;
    private final ClassQueryFacade classes;

    public CourseQueryFacadeImpl(CourseMapper courses, CourseClassMapper courseClasses, ClassQueryFacade classes) {
        this.courses = courses;
        this.courseClasses = courseClasses;
        this.classes = classes;
    }

    @Override
    @Transactional(readOnly = true)
    public CourseLearningContext requireVisibleForStudent(long courseId, long studentId) {
        var course = courses.selectById(courseId);
        if (course == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        // 与现有作业课程选项保持一致：至少加入该课程关联的一个班级。
        var joined = new HashSet<>(classes.findClassIdsByStudentId(studentId));
        if (courseClasses.selectClassIds(courseId).stream().noneMatch(joined::contains)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看该课程");
        }
        return new CourseLearningContext(course.getId(), course.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseLearningContext requireVisibleForStaff(long courseId, long operatorId, String operatorRole) {
        var course = courses.selectById(courseId);
        if (course == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        boolean admin = "ADMIN".equals(operatorRole);
        if (!admin && (!"TEACHER".equals(operatorRole)
                || !Objects.equals(course.getTeacherId(), operatorId))) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看该课程");
        }
        return new CourseLearningContext(course.getId(), course.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseLearningContext> listVisibleForStaff(long operatorId, String operatorRole) {
        var query = Wrappers.<Course>lambdaQuery()
                .select(Course::getId, Course::getName);
        if (!"ADMIN".equals(operatorRole)) {
            if ("TEACHER".equals(operatorRole)) {
                query.eq(Course::getTeacherId, operatorId);
            } else {
                throw new BusinessException(ErrorCode.FORBIDDEN, "仅教师或管理员可读取课程列表");
            }
        }
        query.orderByAsc(Course::getName).orderByAsc(Course::getId);
        return courses.selectList(query).stream()
                .map(course -> new CourseLearningContext(course.getId(), course.getName()))
                .toList();
    }

}
