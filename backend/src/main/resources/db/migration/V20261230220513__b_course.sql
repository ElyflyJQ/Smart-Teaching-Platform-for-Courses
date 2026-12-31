-- B：课程管理。依赖 A 已创建的 sys_user 和 school_class。
-- 本迁移只建课程与班级关联表，不写入演示数据，也不修改 A 的表。

CREATE TABLE `course`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '课程主键',
    `name`       VARCHAR(100)    NOT NULL COMMENT '课程名称',
    `teacher_id` BIGINT UNSIGNED NOT NULL COMMENT '授课教师；教师角色由业务层校验',
    `outline`    TEXT            NULL COMMENT '课程大纲',
    `intro_html` MEDIUMTEXT      NULL COMMENT '课程富文本介绍',
    `status`     ENUM('DRAFT', 'ACTIVE', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT' COMMENT '草稿、启用、归档',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_course_teacher_status` (`teacher_id`, `status`),
    CONSTRAINT `fk_course_teacher`
        FOREIGN KEY (`teacher_id`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'B-课程管理：课程基本信息';

CREATE TABLE `course_class`
(
    `course_id` BIGINT UNSIGNED NOT NULL COMMENT '课程 ID',
    `class_id`  BIGINT UNSIGNED NOT NULL COMMENT '班级 ID',
    PRIMARY KEY (`course_id`, `class_id`),
    KEY `idx_course_class_class` (`class_id`),
    CONSTRAINT `fk_course_class_course`
        FOREIGN KEY (`course_id`) REFERENCES `course` (`id`)
            ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT `fk_course_class_class`
        FOREIGN KEY (`class_id`) REFERENCES `school_class` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'B-课程管理：课程与班级的关联';
