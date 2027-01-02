ALTER TABLE question_type ADD course_id BIGINT UNSIGNED NULL,
    ADD FOREIGN KEY(course_id) REFERENCES course(id);
UPDATE question_type t JOIN (
    SELECT teacher_id,name,MIN(id) AS id FROM course GROUP BY teacher_id,name HAVING COUNT(*)=1
) c ON c.teacher_id=t.created_by AND c.name=t.course_name SET t.course_id=c.id;
