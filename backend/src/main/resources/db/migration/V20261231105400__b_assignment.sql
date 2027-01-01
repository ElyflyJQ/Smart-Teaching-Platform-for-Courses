-- B：文本作业与学生最新提交。已有课程、班级、用户表只作为外键目标。
CREATE TABLE assignment
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    course_id   BIGINT UNSIGNED NOT NULL,
    class_id    BIGINT UNSIGNED NOT NULL,
    title       VARCHAR(100) NOT NULL,
    requirement TEXT NOT NULL,
    start_at    DATETIME NOT NULL,
    deadline    DATETIME NOT NULL,
    created_by  BIGINT UNSIGNED NOT NULL,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_assignment_course_deadline (course_id, deadline),
    KEY idx_assignment_class_deadline (class_id, deadline),
    KEY idx_assignment_creator (created_by),
    CONSTRAINT ck_assignment_window CHECK (deadline > start_at),
    CONSTRAINT fk_assignment_course FOREIGN KEY (course_id) REFERENCES course (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_class FOREIGN KEY (class_id) REFERENCES school_class (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_creator FOREIGN KEY (created_by) REFERENCES sys_user (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='B-作业：面向一个课程下的一个班级';

CREATE TABLE assignment_submission
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    assignment_id BIGINT UNSIGNED NOT NULL,
    student_id    BIGINT UNSIGNED NOT NULL,
    content       TEXT NOT NULL,
    submitted_at  DATETIME NOT NULL,
    score         TINYINT UNSIGNED NULL,
    comment       VARCHAR(1000) NULL,
    graded_by     BIGINT UNSIGNED NULL,
    graded_at     DATETIME NULL,
    updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_assignment_submission_student (assignment_id, student_id),
    KEY idx_assignment_submission_student (student_id),
    KEY idx_assignment_submission_grader (graded_by),
    CONSTRAINT ck_assignment_submission_score CHECK (score BETWEEN 0 AND 100),
    CONSTRAINT fk_assignment_submission_assignment FOREIGN KEY (assignment_id)
        REFERENCES assignment (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_submission_student FOREIGN KEY (student_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_submission_grader FOREIGN KEY (graded_by) REFERENCES sys_user (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='B-作业提交：每名学生每个作业只保留最新文本与批改结果';
