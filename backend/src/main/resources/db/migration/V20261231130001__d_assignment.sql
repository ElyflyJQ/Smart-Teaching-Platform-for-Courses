CREATE TABLE experiment_recipient (
 experiment_id BIGINT NOT NULL,
 student_id BIGINT NOT NULL,
 PRIMARY KEY(experiment_id,student_id),
 INDEX(student_id,experiment_id),
 FOREIGN KEY(experiment_id) REFERENCES experiment(id)
);
CREATE INDEX submission_history ON experiment_submission(student_id,experiment_id,id);
