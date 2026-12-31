CREATE TABLE ai_conversation
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id       BIGINT UNSIGNED NOT NULL,
    course_id     BIGINT UNSIGNED NULL,
    assignment_id BIGINT UNSIGNED NULL,
    title         VARCHAR(120) NOT NULL,
    created_by    BIGINT UNSIGNED NOT NULL,
    revision      BIGINT UNSIGNED NOT NULL DEFAULT 0,
    created_at    DATETIME NOT NULL,
    updated_at    DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_ai_conversation_user_updated (user_id, updated_at, id),
    CONSTRAINT fk_ai_conversation_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_ai_conversation_creator FOREIGN KEY (created_by) REFERENCES sys_user (id),
    CONSTRAINT fk_ai_conversation_course FOREIGN KEY (course_id) REFERENCES course (id) ON DELETE SET NULL,
    CONSTRAINT fk_ai_conversation_assignment FOREIGN KEY (assignment_id) REFERENCES assignment (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='B-课程助教的学生私有会话';

CREATE TABLE ai_message
(
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    conversation_id     BIGINT UNSIGNED NOT NULL,
    role                VARCHAR(9) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    content             TEXT NOT NULL,
    assignment_snapshot TEXT NULL,
    created_at          DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_ai_message_conversation_id (conversation_id, id),
    CONSTRAINT ck_ai_message_role CHECK (role IN ('user', 'assistant')),
    CONSTRAINT fk_ai_message_conversation FOREIGN KEY (conversation_id)
        REFERENCES ai_conversation (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='B-助教文本消息及生成时使用的题目快照';
