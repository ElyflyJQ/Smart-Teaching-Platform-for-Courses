package com.courseplatform.module.experiment.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.exception.*;
import com.courseplatform.module.judge.service.LocalJudge;
import com.courseplatform.module.knowledge.api.KnowledgeLinks;
import com.courseplatform.module.user.api.UserAccountFacade;
import com.courseplatform.security.LoginUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/practice")
@Profile("!shell")
@PreAuthorize("hasRole('STUDENT')")
public class PracticeController {
    private final JdbcTemplate db;
    private final UserAccountFacade users;
    private final LocalJudge judge;
    private final TransactionTemplate tx;
    private final KnowledgeLinks links;
    public PracticeController(JdbcTemplate db,UserAccountFacade users,LocalJudge judge,TransactionTemplate tx, KnowledgeLinks links) {
        this.links=links;
        this.db=db;
        this.users=users;
        this.judge=judge;
        this.tx=tx;
    }

    record Recipient(@NotBlank String studentNo) {}
    record Answer(@NotBlank @Size(max=16000) String source) {}
    record Problem(long id,long courseId,String title,String requirements,List<KnowledgeLinks.Chapter> chapters) {}
    record Workspace(List<Problem> problems,List<String> programs,boolean enabled,boolean isolated) {}
    record Submission(long id,String source,String time,String status,String verdict,String message) {}

    record Grade(String number,String name,int attempts,boolean passed,String latest,String time,String source) {}
    @GetMapping("/{id}/grades")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<List<Grade>> grades(@AuthenticationPrincipal LoginUser u,@PathVariable long id) {
        record Row(long student,int attempts,boolean passed,String latest,String time,String source) {}
        var rows=db.query("""
            SELECT r.student_id,COUNT(s.id),MAX(CASE WHEN t.verdict='AC' THEN 1 ELSE 0 END),
              COALESCE(last_task.verdict,last_task.status,'未提交'),last_sub.submitted_at,last_sub.source_code
            FROM experiment_recipient r JOIN experiment e ON e.id=r.experiment_id
            LEFT JOIN experiment_submission s ON s.experiment_id=e.id AND s.student_id=r.student_id
            LEFT JOIN judge_task t ON t.submission_id=s.id
            LEFT JOIN experiment_submission last_sub ON last_sub.id=(
              SELECT MAX(x.id) FROM experiment_submission x WHERE x.experiment_id=e.id AND x.student_id=r.student_id)
            LEFT JOIN judge_task last_task ON last_task.submission_id=last_sub.id
            WHERE e.owner_id=? AND e.id=?
            GROUP BY r.student_id,last_task.verdict,last_task.status,last_sub.submitted_at,last_sub.source_code
            """,(rs,i)->new Row(rs.getLong(1),rs.getInt(2),rs.getBoolean(3),rs.getString(4),rs.getString(5),rs.getString(6)),u.userId(),id);
        return ApiResponse.success(rows.stream().map(r->{
            var account=users.findUserById(r.student);
            return new Grade(account==null?"":account.studentNo(),account==null?"已注销":account.realName(),
                    r.attempts,r.passed,r.latest,r.time,r.source);
        }).toList());
    }

    @PostMapping("/{id}/classes/{classId}")
    @PreAuthorize("hasRole('TEACHER')")
    @org.springframework.transaction.annotation.Transactional
    public ApiResponse<Integer> distribute(@AuthenticationPrincipal LoginUser u,@PathVariable long id,@PathVariable long classId) {
        var found=db.queryForList("""
            SELECT e.id FROM experiment e JOIN course_class cc ON cc.course_id=e.course_id
            WHERE e.id=? AND e.owner_id=? AND cc.class_id=? FOR UPDATE
            """,Long.class,id,u.userId(),classId);
        if(found.isEmpty()) throw new BusinessException(ErrorCode.FORBIDDEN,"实验与班级不属于同一课程");
        return ApiResponse.success(db.update("""
            INSERT INTO experiment_recipient(experiment_id,student_id)
            SELECT e.id,d.student_id FROM experiment e JOIN d_enrollment d ON d.course_id=e.course_id
            WHERE e.id=? AND d.class_id=? AND NOT EXISTS
            (SELECT 1 FROM experiment_recipient r WHERE r.experiment_id=e.id AND r.student_id=d.student_id)
            """,id,classId));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<Void> assign(@AuthenticationPrincipal LoginUser u,@PathVariable long id,
                                    @Valid @RequestBody Recipient recipient) {
        var student=users.requireEnabledStudentByStudentNo(recipient.studentNo.trim());
        try {
            int n=db.update("""
                INSERT INTO experiment_recipient(experiment_id,student_id)
                SELECT id,? FROM experiment WHERE id=? AND owner_id=? AND EXISTS (SELECT 1 FROM d_enrollment d WHERE d.course_id=experiment.course_id AND d.student_id=?)
                """,student.id(),id,u.userId(),student.id());
            if(n!=1) throw new BusinessException(ErrorCode.BAD_REQUEST,"请检查实验归属和学生是否在本课程关联班级中");
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT,"该学生已收到实验");
        }
        return ApiResponse.success(null);
    }

    @GetMapping
    public ApiResponse<Workspace> list(@AuthenticationPrincipal LoginUser u) {
        var problems=db.query("""
            SELECT e.id,e.course_id,title,requirements FROM experiment e JOIN d_visible_experiment r ON e.id=r.experiment_id
            WHERE r.student_id=? ORDER BY e.id DESC
            """,(rs,i)->new Problem(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),links.tree(rs.getLong(1))),u.userId());
        return ApiResponse.success(new Workspace(problems,LocalJudge.PROGRAMS,judge.enabled(),judge.isolated()));
    }

    @PostMapping("/{id}")
    public ApiResponse<Long> submit(@AuthenticationPrincipal LoginUser u,@PathVariable long id,@Valid @RequestBody Answer a) {
        var cases=db.query("""
            SELECT stdin,expected FROM experiment_test_case c JOIN d_visible_experiment r
            ON c.experiment_id=r.experiment_id WHERE r.student_id=? AND c.experiment_id=? ORDER BY c.id
            """,(rs,i)->new LocalJudge.Sample(rs.getString(1),rs.getString(2)),u.userId(),id);
        if(cases.isEmpty()) throw new BusinessException(ErrorCode.NOT_FOUND);
        int program=LocalJudge.PROGRAMS.indexOf(a.source.replace("\r\n","\n").strip());
        boolean run=judge.isolated() || (judge.enabled() && program>=0);
        long submission=tx.execute(status -> {
            db.update("INSERT INTO experiment_submission(experiment_id,student_id,source_code) VALUES (?,?,?)",id,u.userId(),a.source);
            long key=db.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
            db.update("INSERT INTO judge_task(submission_id,status,result_text) VALUES (?,?,?)",key,
                    run?"PENDING":"SAVED",run?"等待评测":"已保存，未执行。本机仅评测预设示例");
            return key;
        });
        if(run) judge.enqueue(submission,judge.isolated()?a.source:LocalJudge.PROGRAMS.get(program),cases);
        return ApiResponse.success(submission);
    }

    @GetMapping("/{id}")
    public ApiResponse<List<Submission>> history(@AuthenticationPrincipal LoginUser u,@PathVariable long id) {
        return ApiResponse.success(db.query("""
            SELECT s.id,source_code,submitted_at,status,verdict,result_text FROM experiment_submission s
            JOIN judge_task t ON s.id=t.submission_id WHERE student_id=? AND experiment_id=? AND EXISTS (SELECT 1 FROM d_visible_experiment v WHERE v.student_id=s.student_id AND v.experiment_id=s.experiment_id) ORDER BY s.id DESC LIMIT 30
            """,(rs,i)->new Submission(rs.getLong(1),rs.getString(2),rs.getString(3),
            rs.getString(4),rs.getString(5),rs.getString(6)),u.userId(),id));
    }
}
