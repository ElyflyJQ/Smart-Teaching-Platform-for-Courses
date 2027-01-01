package com.courseplatform.module.course.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** 课程信息与生命周期；创建、更新时间由数据库生成。 */
@TableName("course")
public class Course {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_ARCHIVED = "ARCHIVED";

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long teacherId;
    private String outline;
    private String introHtml;
    private String status;

    protected Course() {
        // MyBatis 映射查询结果时使用。
    }

    private Course(String name, Long teacherId, String outline, String introHtml) {
        this.name = name;
        this.teacherId = teacherId;
        this.outline = outline;
        this.introHtml = introHtml;
        this.status = STATUS_DRAFT;
    }

    public static Course draft(String name, Long teacherId, String outline, String introHtml) {
        return new Course(name, teacherId, outline, introHtml);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public Long getTeacherId() {
        return teacherId;
    }

    public String getOutline() {
        return outline;
    }

    public String getIntroHtml() {
        return introHtml;
    }

    public String getStatus() {
        return status;
    }
}
