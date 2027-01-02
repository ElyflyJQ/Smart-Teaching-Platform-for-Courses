-- NULL course_id denotes a private teacher draft until course integration.
CREATE TABLE knowledge_chapter (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, owner_id BIGINT NOT NULL, course_id BIGINT,
 name VARCHAR(80) NOT NULL, INDEX(owner_id,course_id)
);
CREATE TABLE knowledge_point (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, chapter_id BIGINT NOT NULL,
 name VARCHAR(80) NOT NULL, description TEXT NOT NULL,
 FOREIGN KEY(chapter_id) REFERENCES knowledge_chapter(id) ON DELETE CASCADE
);
CREATE TABLE knowledge_link (
 biz_type VARCHAR(24) NOT NULL, biz_id BIGINT NOT NULL, knowledge_point_id BIGINT NOT NULL,
 PRIMARY KEY(biz_type,biz_id,knowledge_point_id),
 FOREIGN KEY(knowledge_point_id) REFERENCES knowledge_point(id) ON DELETE CASCADE
);
CREATE TABLE experiment (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, owner_id BIGINT NOT NULL, course_id BIGINT,
 title VARCHAR(100) NOT NULL, requirements TEXT NOT NULL, INDEX(owner_id,course_id)
);
CREATE TABLE experiment_test_case (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, experiment_id BIGINT NOT NULL,
 stdin TEXT NOT NULL, expected TEXT NOT NULL,
 FOREIGN KEY(experiment_id) REFERENCES experiment(id) ON DELETE CASCADE
);
CREATE TABLE experiment_submission (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, experiment_id BIGINT NOT NULL, student_id BIGINT NOT NULL,
 source_code MEDIUMTEXT NOT NULL, submitted_at DATETIME DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(experiment_id) REFERENCES experiment(id)
);
CREATE TABLE judge_task (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, submission_id BIGINT NOT NULL UNIQUE,
 status VARCHAR(24) NOT NULL DEFAULT 'PENDING', verdict VARCHAR(24), result_text TEXT,
 created_at DATETIME DEFAULT CURRENT_TIMESTAMP, INDEX(status,id),
 FOREIGN KEY(submission_id) REFERENCES experiment_submission(id)
);
