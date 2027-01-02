package com.courseplatform.module.knowledge.controller;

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
@RequestMapping("/api/knowledge")
public class KnowledgeController {
    @org.springframework.beans.factory.annotation.Autowired
    private com.courseplatform.module.course.api.CourseQueryFacade courses;

    @GetMapping("/courses")
    @PreAuthorize("hasAnyRole('TEACHER','STUDENT','ADMIN')")
    public ApiResponse<?> options(@AuthenticationPrincipal LoginUser u) {
        if (!"STUDENT".equals(u.role())) return ApiResponse.success(courses.listVisibleForStaff(u.userId(),u.role()));
        return ApiResponse.success(db.queryForList("""
            SELECT DISTINCT c.id,c.name FROM course c JOIN d_enrollment d ON d.course_id=c.id
            WHERE d.student_id=? ORDER BY c.name,c.id
            """,u.userId()));
    }

    private final JdbcTemplate db;
    public KnowledgeController(JdbcTemplate db) { this.db = db; }

    record Chapter(long id, String name, List<Point> points) {}
    record Point(long id, String name, String description) {}
    record Form(@NotBlank @Size(max=80) String name, @NotNull @Size(max=8000) String description) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER','STUDENT','ADMIN')")
    @Transactional(readOnly=true)
    public ApiResponse<Collection<Chapter>> tree(@AuthenticationPrincipal LoginUser user,@RequestParam long courseId) {
        if ("STUDENT".equals(user.role())) courses.requireVisibleForStudent(courseId,user.userId());
        else courses.requireVisibleForStaff(courseId,user.userId(),user.role());
        Map<Long,Chapter> tree = new LinkedHashMap<>();
        db.query("""
            SELECT c.id,c.name,p.id,p.name,p.description FROM knowledge_chapter c
            LEFT JOIN knowledge_point p ON p.chapter_id=c.id
            WHERE c.course_id=? ORDER BY c.id,p.id
            """, rs -> {
                long id = rs.getLong(1);
                String name = rs.getString(2);
                Chapter c = tree.computeIfAbsent(id, k -> new Chapter(k,name,new ArrayList<>()));
                if (rs.getObject(3)!=null) c.points.add(new Point(rs.getLong(3),rs.getString(4),rs.getString(5)));
            }, courseId);
        return ApiResponse.success(tree.values());
    }

    private ApiResponse<Void> checked(int count) {
        if (count != 1) throw new BusinessException(ErrorCode.NOT_FOUND);
        return ApiResponse.success(null);
    }

    @PostMapping("/chapters")
    public ApiResponse<Void> create(@AuthenticationPrincipal LoginUser u, @RequestParam long courseId, @Valid @RequestBody Form f) {
        courses.requireVisibleForStaff(courseId,u.userId(),u.role());
        return checked(db.update("INSERT INTO knowledge_chapter(course_id,owner_id,name) VALUES (?,?,?)",courseId,u.userId(),f.name.trim()));
    }

    @PutMapping("/chapters/{id}")
    public ApiResponse<Void> rename(@AuthenticationPrincipal LoginUser u, @PathVariable long id, @Valid @RequestBody Form f) {
        return checked(db.update("UPDATE knowledge_chapter SET name=? WHERE id=? AND owner_id=?",
                f.name.trim(),id,u.userId()));
    }

    @PostMapping("/chapters/{id}/points")
    public ApiResponse<Void> add(@AuthenticationPrincipal LoginUser u, @PathVariable long id, @Valid @RequestBody Form f) {
        return checked(db.update("""
            INSERT INTO knowledge_point(chapter_id,name,description)
            SELECT id,?,? FROM knowledge_chapter WHERE id=? AND owner_id=?
            """,f.name.trim(),f.description,id,u.userId()));
    }

    @PutMapping("/points/{id}")
    public ApiResponse<Void> update(@AuthenticationPrincipal LoginUser u, @PathVariable long id, @Valid @RequestBody Form f) {
        return checked(db.update("""
            UPDATE knowledge_point p JOIN knowledge_chapter c ON c.id=p.chapter_id SET p.name=?,p.description=?
            WHERE p.id=? AND c.owner_id=?
            """,f.name.trim(),f.description,id,u.userId()));
    }

    @DeleteMapping("/chapters/{id}")
    public ApiResponse<Void> deleteChapter(@AuthenticationPrincipal LoginUser u, @PathVariable long id) {
        return checked(db.update("DELETE FROM knowledge_chapter WHERE id=? AND owner_id=?",id,u.userId()));
    }

    @DeleteMapping("/points/{id}")
    public ApiResponse<Void> deletePoint(@AuthenticationPrincipal LoginUser u, @PathVariable long id) {
        return checked(db.update("""
            DELETE p FROM knowledge_point p JOIN knowledge_chapter c ON c.id=p.chapter_id
            WHERE p.id=? AND c.owner_id=?
            """,id,u.userId()));
    }
}
