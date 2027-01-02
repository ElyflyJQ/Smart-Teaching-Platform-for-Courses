package com.courseplatform.module.experiment.controller;

import com.courseplatform.module.knowledge.api.KnowledgeLinks;
import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import com.courseplatform.security.LoginUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@Profile("!shell")
@PreAuthorize("hasRole('TEACHER')")
@RequestMapping("/api/experiments")
public class ExperimentController {
    @org.springframework.beans.factory.annotation.Autowired private com.courseplatform.module.course.api.CourseQueryFacade courses;
    private final JdbcTemplate db;
    private final KnowledgeLinks links;
    public ExperimentController(JdbcTemplate db, KnowledgeLinks links) {
        this.db = db;
        this.links = links;
    }

    record Sample(@NotNull @Size(max=8000) String stdin, @NotNull @Size(max=8000) String expected) {}
    record Draft(@Positive long courseId, @NotBlank @Size(max=100) String title, @NotBlank @Size(max=8000) String requirements,
                 @NotNull @Size(max=100) Set<@NotNull Long> ids,
                 @NotEmpty @Size(max=20) List<@NotNull @Valid Sample> cases) {}
    record Item(long id, boolean published, String title, String requirements, List<Long> ids, List<Sample> cases) {}

    @PostMapping
    @Transactional
    public ApiResponse<Long> create(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody Draft draft) {
        courses.requireVisibleForStaff(draft.courseId,user.userId(),user.role());
        db.update("INSERT INTO experiment(course_id,owner_id,title,requirements) VALUES (?,?,?,?)",draft.courseId,
                user.userId(),draft.title.trim(),draft.requirements);
        long id = db.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
        links.attachExperiment(draft.courseId,id,draft.ids);
        for (Sample sample : draft.cases)
            db.update("INSERT INTO experiment_test_case(experiment_id,stdin,expected) VALUES (?,?,?)",
                    id,sample.stdin,sample.expected);
        return ApiResponse.success(id);
    }

    private boolean lock(long owner,long id,long course) {
        var records=db.queryForList("SELECT id FROM experiment WHERE owner_id=? AND id=? AND course_id=? FOR UPDATE",
                Long.class,owner,id,course);
        if(records.isEmpty()) throw new BusinessException(ErrorCode.NOT_FOUND);
        return db.queryForObject("SELECT COUNT(*) FROM experiment_recipient WHERE experiment_id=?",Integer.class,id)>0;
    }

    @PutMapping("/{id}")
    @Transactional
    public ApiResponse<Void> edit(@AuthenticationPrincipal LoginUser user,@PathVariable long id,@Valid @RequestBody Draft draft) {
        if(lock(user.userId(),id,draft.courseId)) {
            var stored=db.query("SELECT stdin,expected FROM experiment_test_case WHERE experiment_id=? ORDER BY id",
                    (row,i)->new Sample(row.getString(1),row.getString(2)),id);
            if(!stored.equals(draft.cases) || db.queryForObject(
                    "SELECT COUNT(*) FROM experiment WHERE id=? AND BINARY title=? AND BINARY requirements=?",
                    Integer.class,id,draft.title.trim(),draft.requirements)==0)
                throw new BusinessException(ErrorCode.CONFLICT,"实验已分配，只能调整关联知识点");
        } else {
            db.update("UPDATE experiment SET title=?,requirements=? WHERE id=?",draft.title.trim(),draft.requirements,id);
            db.update("DELETE FROM experiment_test_case WHERE experiment_id=?",id);
            for (Sample sample : draft.cases)
                db.update("INSERT INTO experiment_test_case(experiment_id,stdin,expected) VALUES (?,?,?)",
                        id,sample.stdin,sample.expected);
        }
        links.replace(draft.courseId,KnowledgeLinks.Kind.EXPERIMENT,id,draft.ids);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ApiResponse<Void> remove(@AuthenticationPrincipal LoginUser user,@PathVariable long id,@RequestParam long courseId) {
        if(lock(user.userId(),id,courseId)) throw new BusinessException(ErrorCode.CONFLICT,"已分配的实验不能删除");
        links.replace(courseId,KnowledgeLinks.Kind.EXPERIMENT,id,Set.of());
        db.update("DELETE FROM experiment WHERE id=?",id);
        return ApiResponse.success(null);
    }

    @GetMapping
    @Transactional(readOnly=true)
    public ApiResponse<List<Item>> list(@AuthenticationPrincipal LoginUser user,@RequestParam long courseId) {
        courses.requireVisibleForStaff(courseId,user.userId(),user.role());
        return ApiResponse.success(db.query("""
            SELECT id,title,requirements,EXISTS(SELECT 1 FROM experiment_recipient r WHERE r.experiment_id=e.id) FROM experiment e WHERE owner_id=? AND course_id=? ORDER BY id DESC
            """,(rs,i) -> {
                long id = rs.getLong(1);
                var cases = db.query("SELECT stdin,expected FROM experiment_test_case WHERE experiment_id=? ORDER BY id",
                        (row,n) -> new Sample(row.getString(1),row.getString(2)),id);
                return new Item(id,rs.getBoolean(4),rs.getString(2),rs.getString(3),links.points(id),cases);
            },user.userId(),courseId));
    }
}
