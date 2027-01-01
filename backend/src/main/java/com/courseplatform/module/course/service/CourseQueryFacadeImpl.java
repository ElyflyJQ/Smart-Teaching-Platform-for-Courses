package com.courseplatform.module.course.service;

import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.module.course.api.CourseLearningContext;
import com.courseplatform.module.course.api.CourseQueryFacade;
import com.courseplatform.module.course.mapper.CourseClassMapper;
import com.courseplatform.module.course.mapper.CourseMapper;
import com.courseplatform.module.schoolclass.api.ClassQueryFacade;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;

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
}
