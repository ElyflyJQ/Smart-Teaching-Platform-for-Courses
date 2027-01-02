package com.courseplatform.module.knowledge.api;

import com.courseplatform.common.exception.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.util.Set;

@Service
@Profile("!shell")
public class KnowledgeLinks {
    private final JdbcTemplate db;
    public KnowledgeLinks(JdbcTemplate db) { this.db = db; }

    public enum Kind { EXPERIMENT, ASSIGNMENT, QUESTION }

    // Caller verifies ownership of the business record in its own transaction.
    @org.springframework.transaction.annotation.Transactional
    public void replace(long courseId, Kind kind, long target, Set<Long> points) {
        db.update("DELETE FROM knowledge_link WHERE biz_type=? AND biz_id=?",kind.name(),target);
        attach(courseId,kind,target,points);
    }

    public java.util.List<Long> ids(Kind kind,long target) {
        return db.queryForList("SELECT knowledge_point_id FROM knowledge_link WHERE biz_type=? AND biz_id=?",
                Long.class,kind.name(),target);
    }

    public record Point(long id,String name,String description) {}
    public record Chapter(long id,String name,java.util.List<Point> points) {}

    public java.util.List<Chapter> tree(long experiment) { return tree(Kind.EXPERIMENT,experiment); }

    public java.util.List<Chapter> tree(Kind kind,long experiment) {
        var tree = new java.util.LinkedHashMap<Long,Chapter>();
        db.query("""
            SELECT c.id,c.name,p.id,p.name,p.description FROM knowledge_link l
            JOIN knowledge_point p ON p.id=l.knowledge_point_id JOIN knowledge_chapter c ON c.id=p.chapter_id
            WHERE l.biz_type=? AND l.biz_id=? ORDER BY c.id,p.id
            """,rs->{
                long id=rs.getLong(1);
                String title=rs.getString(2);
                tree.computeIfAbsent(id,k->new Chapter(k,title,new java.util.ArrayList<>()))
                    .points.add(new Point(rs.getLong(3),rs.getString(4),rs.getString(5)));
            },kind.name(),experiment);
        return java.util.List.copyOf(tree.values());
    }

    public void attachExperiment(long courseId, long experiment, Set<Long> points) {
        attach(courseId,Kind.EXPERIMENT,experiment,points);
    }

    private void attach(long courseId,Kind kind,long experiment,Set<Long> points) {
        for (Long point : points) {
            int n = db.update("""
                INSERT INTO knowledge_link(biz_type,biz_id,knowledge_point_id)
                SELECT ?,?,p.id FROM knowledge_point p JOIN knowledge_chapter c ON c.id=p.chapter_id
                WHERE p.id=? AND c.course_id=?
                """,kind.name(),experiment,point,courseId);
            if (n!=1) throw new BusinessException(ErrorCode.BAD_REQUEST,"知识点不存在或无权关联");
        }
    }

    public java.util.List<Long> points(long experiment) {
        return db.queryForList("SELECT knowledge_point_id FROM knowledge_link WHERE biz_type='EXPERIMENT' AND biz_id=?",
                Long.class,experiment);
    }
}
