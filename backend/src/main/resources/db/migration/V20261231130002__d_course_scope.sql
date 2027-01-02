ALTER TABLE knowledge_chapter MODIFY course_id BIGINT UNSIGNED NOT NULL,
    ADD FOREIGN KEY(course_id) REFERENCES course(id);
ALTER TABLE experiment MODIFY course_id BIGINT UNSIGNED NOT NULL,
    ADD FOREIGN KEY(course_id) REFERENCES course(id);
CREATE VIEW d_enrollment AS
    SELECT cc.course_id,cc.class_id,cs.student_id FROM course_class cc
    JOIN class_student cs ON cs.class_id=cc.class_id;
CREATE VIEW d_visible_experiment AS
    SELECT r.student_id,e.id AS experiment_id,e.course_id FROM experiment_recipient r
    JOIN experiment e ON e.id=r.experiment_id
    WHERE EXISTS (SELECT 1 FROM d_enrollment d WHERE d.course_id=e.course_id AND d.student_id=r.student_id);
