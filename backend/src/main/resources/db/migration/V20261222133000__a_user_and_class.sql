-- ============================================================
-- A：用户与认证、班级与学生管理
-- 负责人：成员 A
-- 适用数据库：MySQL 5.7.44（目标服务器实测版本）及以上，兼容 MySQL 8
-- 作用：创建 A 模块的三张业务空表及外键/索引，不插入任何账号或演示数据。
--
-- 表归属：
--   sys_user      用户/登录账号（管理员、教师、学生共用一张账号表，以 role 区分）
--   school_class  班级（关联班主任教师 sys_user.id）
--   class_student 班级-学生成员关系（学生由 sys_user.student_no 关联）
--
-- 边界说明：
--   1. 课程与班级的关联表 course_class 归 B 的 course 模块，不在本脚本提前创建；
--      班级详情展示关联课程时由前端读取 B 提供的课程接口。
--   2. MySQL 5.7 不执行 CHECK 约束；角色与 student_no 的合法组合、班主任必须为教师
--      等业务规则由 A 在 Service 层校验，不能仅依赖数据库类型。
--   3. 初始管理员和演示账号不写死在迁移中，待 A 实现认证初始化逻辑/种子脚本后再写入。
-- ============================================================

-- 统一使用 utf8mb4，避免中文班级名、姓名和表情字符乱码/截断。
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 用户与认证
-- ------------------------------------------------------------
CREATE TABLE `sys_user`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    `username`      VARCHAR(50)     NOT NULL COMMENT '登录用户名；教师注册时填写，学生由教师导入名单时生成/指定',
    `password_hash` VARCHAR(100)    NOT NULL COMMENT '密码哈希（仅保存 BCrypt 结果，禁止保存明文）',
    `role`          VARCHAR(20)     NOT NULL COMMENT '固定角色码：ADMIN / TEACHER / STUDENT',
    `real_name`     VARCHAR(50)     NOT NULL COMMENT '真实姓名/显示名称',
    `student_no`    VARCHAR(32)     DEFAULT NULL COMMENT '学号，仅 STUDENT 角色填写；供按学号关联/添加学生使用',
    `email`         VARCHAR(100)    DEFAULT NULL COMMENT '邮箱，可选，用于个人信息展示/联系',
    `phone`         VARCHAR(20)     DEFAULT NULL COMMENT '手机号，可选，用于个人信息展示/联系',
    `status`        TINYINT         NOT NULL DEFAULT 1 COMMENT '账号状态：1=启用，0=停用；停用后禁止登录',
    `last_login_at` DATETIME        DEFAULT NULL COMMENT '最近一次登录成功时间，由 A 的登录逻辑更新',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_username` (`username`),
    UNIQUE KEY `uk_sys_user_student_no` (`student_no`),
    KEY `idx_sys_user_role_status` (`role`, `status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'A-用户与认证：管理员/教师/学生统一账号表';

-- ------------------------------------------------------------
-- 2. 班级
-- ------------------------------------------------------------
CREATE TABLE `school_class`
(
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '班级主键',
    `name`            VARCHAR(50)     NOT NULL COMMENT '班级名称，如“计科 2401 班”',
    `grade`           VARCHAR(20)     NOT NULL COMMENT '年级，如“2024级”；列表按年级、专业分组展示',
    `major`           VARCHAR(50)     NOT NULL COMMENT '专业名称',
    `head_teacher_id` BIGINT UNSIGNED NOT NULL COMMENT '班主任教师账号，外键指向 sys_user.id；业务层校验角色必须为 TEACHER',
    `founded_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '班级成立时间（默认创建时刻），列表显示成立时间',
    `created_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
    `updated_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_school_class_grade_major_name` (`grade`, `major`, `name`),
    KEY `idx_school_class_head_teacher` (`head_teacher_id`),
    KEY `idx_school_class_grade_major` (`grade`, `major`),
    CONSTRAINT `fk_school_class_head_teacher`
        FOREIGN KEY (`head_teacher_id`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'A-班级和学生管理：班级基本信息';

-- ------------------------------------------------------------
-- 3. 班级与学生成员关系
-- ------------------------------------------------------------
CREATE TABLE `class_student`
(
    `class_id`   BIGINT UNSIGNED NOT NULL COMMENT '班级 ID，外键指向 school_class.id',
    `student_id` BIGINT UNSIGNED NOT NULL COMMENT '学生用户 ID，外键指向 sys_user.id；业务层校验角色必须为 STUDENT',
    `joined_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入班级时间',
    PRIMARY KEY (`class_id`, `student_id`),
    KEY `idx_class_student_student` (`student_id`),
    CONSTRAINT `fk_class_student_class`
        FOREIGN KEY (`class_id`) REFERENCES `school_class` (`id`)
            ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT `fk_class_student_student`
        FOREIGN KEY (`student_id`) REFERENCES `sys_user` (`id`)
            ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'A-班级和学生管理：班级学生名单（手动添加/移除即增删本表记录）';
