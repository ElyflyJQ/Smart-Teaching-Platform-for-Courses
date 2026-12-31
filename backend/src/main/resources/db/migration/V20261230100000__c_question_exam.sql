-- ============================================================
-- C：题型和题库管理、考试管理
-- 负责人：成员 C（崔译文）
-- 适用数据库：MySQL 5.7.44 及以上，兼容 MySQL 8
-- 作用：创建 C 模块的 8 张业务空表及外键/索引，不插入任何演示数据。
--
-- 表归属：
--   question_type    题型（某课程下的题型，如 单选题/多选题/判断题/填空题/简答题）
--   question_bank    题库（挂在题型下，题库下存放题目）
--   question         题目（题干、选项、答案、解析、难度）
--   exam             考试（课程名、名称、时长、起止时间）
--   exam_class       考试关联班级（关联 A 的 school_class.id）
--   exam_question    试卷题目（题目、分值、顺序）
--   exam_submission  学生交卷记录（客观分、主观分、总分、状态）
--   exam_answer      作答明细（学生答案、是否正确、得分）
--
-- 边界说明：
--   1. B 的 course 模块尚未合入，本模块先用 course_name 文本标识课程，
--      后续 B 提供课程表/接口后再新增迁移补 course_id，不回头修改本脚本。
--   2. 教师数据归属按 created_by（创建人）判断，教师只能操作自己创建的
--      题型、题库、题目与考试；学生是否在考试关联班级内，由 exam 模块通过
--      schoolclass 的只读接口 ClassQueryFacade 判断。
--   3. MySQL 5.7 不执行 CHECK 约束；难度、作答方式、状态等枚举值由 Service
--      层和 Java enum 校验，不能只依赖数据库类型。
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 题型
-- ------------------------------------------------------------
CREATE TABLE `question_type`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '题型主键',
    `course_name`  VARCHAR(100)    NOT NULL COMMENT '所属课程名称（B 的课程模块合入前先用文本标识）',
    `name`         VARCHAR(50)     NOT NULL COMMENT '题型名称，如 单选题、多选题、判断题、填空题、简答题',
    `answer_mode`  VARCHAR(20)     NOT NULL COMMENT '作答方式：SINGLE_CHOICE / MULTIPLE_CHOICE / TRUE_FALSE / FILL_BLANK / SUBJECTIVE',
    `description`  VARCHAR(255)    DEFAULT NULL COMMENT '题型说明，可选',
    `created_by`   BIGINT UNSIGNED NOT NULL COMMENT '创建教师账号，外键指向 sys_user.id',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_question_type_creator_course_name` (`created_by`, `course_name`, `name`),
    KEY `idx_question_type_course_name` (`course_name`),
    CONSTRAINT `fk_question_type_created_by`
        FOREIGN KEY (`created_by`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-题型和题库：课程下的题型';

-- ------------------------------------------------------------
-- 2. 题库
-- ------------------------------------------------------------
CREATE TABLE `question_bank`
(
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '题库主键',
    `question_type_id` BIGINT UNSIGNED NOT NULL COMMENT '所属题型，外键指向 question_type.id',
    `name`             VARCHAR(100)    NOT NULL COMMENT '题库名称',
    `description`      VARCHAR(255)    DEFAULT NULL COMMENT '题库说明，可选',
    `created_by`       BIGINT UNSIGNED NOT NULL COMMENT '创建教师账号，外键指向 sys_user.id',
    `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_question_bank_type_name` (`question_type_id`, `name`),
    KEY `idx_question_bank_created_by` (`created_by`),
    CONSTRAINT `fk_question_bank_type`
        FOREIGN KEY (`question_type_id`) REFERENCES `question_type` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT `fk_question_bank_created_by`
        FOREIGN KEY (`created_by`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-题型和题库：题型下属题库';

-- ------------------------------------------------------------
-- 3. 题目
-- ------------------------------------------------------------
CREATE TABLE `question`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '题目主键',
    `bank_id`      BIGINT UNSIGNED NOT NULL COMMENT '所属题库，外键指向 question_bank.id',
    `stem`         TEXT            NOT NULL COMMENT '题干',
    `options_json` TEXT            DEFAULT NULL COMMENT '选项 JSON 数组，如 [{"key":"A","content":"..."}]；主观题/填空题为空',
    `answer`       TEXT            NOT NULL COMMENT '答案：单选"A"、多选"A,C"、判断"T"/"F"、填空为参考文本、简答为参考答案',
    `analysis`     TEXT            DEFAULT NULL COMMENT '答案解析，可选',
    `difficulty`   VARCHAR(10)     NOT NULL DEFAULT 'MEDIUM' COMMENT '难度：EASY / MEDIUM / HARD',
    `created_by`   BIGINT UNSIGNED NOT NULL COMMENT '创建教师账号，外键指向 sys_user.id',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_question_bank` (`bank_id`),
    KEY `idx_question_created_by` (`created_by`),
    CONSTRAINT `fk_question_bank`
        FOREIGN KEY (`bank_id`) REFERENCES `question_bank` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT `fk_question_created_by`
        FOREIGN KEY (`created_by`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-题型和题库：题目';

-- ------------------------------------------------------------
-- 4. 考试
-- ------------------------------------------------------------
CREATE TABLE `exam`
(
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '考试主键',
    `course_name`      VARCHAR(100)    NOT NULL COMMENT '所属课程名称（B 的课程模块合入前先用文本标识）',
    `name`             VARCHAR(100)    NOT NULL COMMENT '考试名称',
    `duration_minutes` INT             NOT NULL COMMENT '考试时长（分钟）',
    `start_time`       DATETIME        NOT NULL COMMENT '考试开始时间',
    `end_time`         DATETIME        NOT NULL COMMENT '考试结束时间；状态按当前时间与起止时间实时计算',
    `created_by`       BIGINT UNSIGNED NOT NULL COMMENT '创建教师账号，外键指向 sys_user.id',
    `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_exam_creator_course_name` (`created_by`, `course_name`, `name`),
    KEY `idx_exam_course_start` (`course_name`, `start_time`),
    KEY `idx_exam_created_by` (`created_by`),
    CONSTRAINT `fk_exam_created_by`
        FOREIGN KEY (`created_by`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-考试管理：考试';

-- ------------------------------------------------------------
-- 5. 考试关联班级
-- ------------------------------------------------------------
CREATE TABLE `exam_class`
(
    `exam_id`  BIGINT UNSIGNED NOT NULL COMMENT '考试 ID，外键指向 exam.id',
    `class_id` BIGINT UNSIGNED NOT NULL COMMENT '班级 ID，外键指向 A 的 school_class.id',
    PRIMARY KEY (`exam_id`, `class_id`),
    KEY `idx_exam_class_class` (`class_id`),
    CONSTRAINT `fk_exam_class_exam`
        FOREIGN KEY (`exam_id`) REFERENCES `exam` (`id`)
            ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT `fk_exam_class_class`
        FOREIGN KEY (`class_id`) REFERENCES `school_class` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-考试管理：考试关联班级（决定哪些班级的学生可参加）';

-- ------------------------------------------------------------
-- 6. 试卷题目
-- ------------------------------------------------------------
CREATE TABLE `exam_question`
(
    `exam_id`     BIGINT UNSIGNED NOT NULL COMMENT '考试 ID，外键指向 exam.id',
    `question_id` BIGINT UNSIGNED NOT NULL COMMENT '题目 ID，外键指向 question.id',
    `score`       DECIMAL(7, 2)    NOT NULL DEFAULT 10.00 COMMENT '本题分值，大于 0',
    `sort_order`  INT             NOT NULL DEFAULT 0 COMMENT '题目在试卷中的顺序',
    PRIMARY KEY (`exam_id`, `question_id`),
    KEY `idx_exam_question_question` (`question_id`),
    CONSTRAINT `fk_exam_question_exam`
        FOREIGN KEY (`exam_id`) REFERENCES `exam` (`id`)
            ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT `fk_exam_question_question`
        FOREIGN KEY (`question_id`) REFERENCES `question` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-考试管理：试卷题目与分值';

-- ------------------------------------------------------------
-- 7. 学生交卷记录
-- ------------------------------------------------------------
CREATE TABLE `exam_submission`
(
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '交卷记录主键',
    `exam_id`          BIGINT UNSIGNED NOT NULL COMMENT '考试 ID，外键指向 exam.id',
    `student_id`       BIGINT UNSIGNED NOT NULL COMMENT '学生账号，外键指向 sys_user.id',
    `objective_score`  DECIMAL(7, 2)    NOT NULL DEFAULT 0.00 COMMENT '客观题得分（交卷时自动判分汇总）',
    `subjective_score` DECIMAL(7, 2)    NOT NULL DEFAULT 0.00 COMMENT '主观题得分（教师批阅后汇总）',
    `total_score`      DECIMAL(7, 2)    NOT NULL DEFAULT 0.00 COMMENT '总分 = objective_score + subjective_score',
    `status`           VARCHAR(20)     NOT NULL DEFAULT 'SUBMITTED' COMMENT '状态：SUBMITTED=已交卷待批阅（无主观题时直接 GRADED）/ GRADED=已出分',
    `submitted_at`     DATETIME        NOT NULL COMMENT '交卷时间',
    `graded_at`        DATETIME        DEFAULT NULL COMMENT '完成批阅（出分）时间',
    `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_exam_submission_exam_student` (`exam_id`, `student_id`),
    KEY `idx_exam_submission_student` (`student_id`),
    CONSTRAINT `fk_exam_submission_exam`
        FOREIGN KEY (`exam_id`) REFERENCES `exam` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT `fk_exam_submission_student`
        FOREIGN KEY (`student_id`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-考试管理：学生交卷与成绩';

-- ------------------------------------------------------------
-- 8. 作答明细
-- ------------------------------------------------------------
CREATE TABLE `exam_answer`
(
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '作答明细主键',
    `submission_id`  BIGINT UNSIGNED NOT NULL COMMENT '交卷记录 ID，外键指向 exam_submission.id',
    `question_id`    BIGINT UNSIGNED NOT NULL COMMENT '题目 ID，外键指向 question.id',
    `answer_text`    TEXT            DEFAULT NULL COMMENT '学生提交的答案文本',
    `is_correct`     TINYINT         DEFAULT NULL COMMENT '客观题是否正确：1=正确，0=错误；主观题为空',
    `score`          DECIMAL(7, 2)   DEFAULT NULL COMMENT '本题得分；主观题批阅前为空',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_exam_answer_submission_question` (`submission_id`, `question_id`),
    KEY `idx_exam_answer_question` (`question_id`),
    CONSTRAINT `fk_exam_answer_submission`
        FOREIGN KEY (`submission_id`) REFERENCES `exam_submission` (`id`)
            ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT `fk_exam_answer_question`
        FOREIGN KEY (`question_id`) REFERENCES `question` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'C-考试管理：学生每题作答与得分';
