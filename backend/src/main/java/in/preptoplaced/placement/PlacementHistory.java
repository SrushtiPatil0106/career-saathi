package in.preptoplaced.placement;

import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Keep the external AI call outside of the transaction. Retain only curated skills and consent. */
@Repository
public class PlacementHistory {
    private final JdbcTemplate db;

    public PlacementHistory(JdbcTemplate db) {
        this.db = db;
    }

    public record Summary(UUID id, String career, OffsetDateTime createdAt, List<String> found, List<String> gaps, boolean hasPlan) {}

    @Transactional
    public UUID recordComparison(UUID owner, String role, String kind, List<String> found, List<String> gaps, boolean consent) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO placement_analysis (id,user_id,kind,career,consent_at,notice_version,provider) VALUES(?,?,?,?,?,?,?)",
                id, owner, kind, role, consent ? OffsetDateTime.now() : null,
                consent ? kind + ("resume".equals(kind) ? "-review-v2" : "-review-v1") : null, consent ? "Google Gemini" : null);
        for (var item : found) db.update("INSERT INTO placement_skill VALUES(?,?,?)", id, item, "found");
        for (var item : gaps) db.update("INSERT INTO placement_skill VALUES(?,?,?)", id, item, "gap");
        return id;
    }

    @Transactional
    public JobPlan recordJob(UUID owner, String role, Comparison.JobReport match, boolean consent) {
        UUID id = recordComparison(owner, role, "job", match.found(), match.gaps(), consent);
        int position = 0;
        for (String skill : match.gaps()) {
            db.update("INSERT INTO job_preparation (analysis_id,position_no,skill_name,priority) VALUES(?,?,?,?)",
                    id, ++position, skill, match.priority(skill));
        }
        return jobPlan(owner, id);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Job preparation plan not found.");
    }

    @Transactional(readOnly = true)
    public JobPlan jobPlan(UUID owner, UUID id) {
        record Header(String career, OffsetDateTime createdAt, int dailyMinutes) {}
        var header = db.query("""
                SELECT a.career, a.created_at, p.daily_minutes
                FROM placement_analysis a JOIN student_profile p ON p.user_id=a.user_id
                WHERE a.user_id=? AND a.id=? AND a.kind='job'
                """, (row,n) -> new Header(row.getString(1),row.getObject(2,OffsetDateTime.class),row.getInt(3)),
                owner,id).stream().findFirst().orElseThrow(PlacementHistory::missing);
        var items = db.query("""
                SELECT t.position_no,t.skill_name,t.priority,s.exercise,s.resource_url,t.completed
                FROM job_preparation t JOIN placement_analysis a ON a.id=t.analysis_id
                LEFT JOIN skill s ON s.name=t.skill_name
                WHERE a.user_id=? AND a.id=? AND a.kind='job' ORDER BY t.position_no
                """, (row,n) -> new JobPlan.Item(row.getInt(1),row.getString(2),row.getString(3),
                row.getString(4),row.getString(5),row.getBoolean(6)),owner,id);
        return JobPlan.schedule(id,header.career(),header.createdAt(),header.dailyMinutes(),items);
    }

    @Transactional
    public JobPlan setCompleted(UUID owner, UUID id, int position, boolean completed) {
        int changed = db.update("""
                UPDATE job_preparation SET completed=? WHERE analysis_id=? AND position_no=?
                AND analysis_id IN (SELECT id FROM placement_analysis WHERE id=? AND user_id=? AND kind='job')
                """, completed,id,position,id,owner);
        if (changed != 1) throw missing();
        return jobPlan(owner,id);
    }

    public List<Summary> history(UUID owner, String kind, int offset) {
        Map<UUID, Summary> reports = new LinkedHashMap<>();
        db.query("""
                SELECT a.id, a.career, a.created_at, s.status, s.skill_name,
                       EXISTS (SELECT 1 FROM job_preparation j WHERE j.analysis_id=a.id) AS has_plan
                FROM (SELECT id, career, created_at FROM placement_analysis
                      WHERE user_id=? AND kind=? ORDER BY created_at DESC, id DESC LIMIT 10 OFFSET ?) a
                LEFT JOIN placement_skill s ON a.id=s.analysis_id
                ORDER BY a.created_at DESC, a.id DESC, s.skill_name
                """, row -> {
            UUID id = row.getObject("id", UUID.class);
            if (!reports.containsKey(id)) {
                reports.put(id, new Summary(id, row.getString("career"), row.getObject("created_at", OffsetDateTime.class),
                        new ArrayList<>(), new ArrayList<>(), row.getBoolean("has_plan")));
            }
            if (row.getString("skill_name") != null) {
                var report = reports.get(id);
                var skills = "found".equals(row.getString("status")) ? report.found() : report.gaps();
                skills.add(row.getString("skill_name"));
            }
        }, owner, kind, offset);
        return List.copyOf(reports.values());
    }

    public boolean remove(UUID owner, UUID id) {
        return db.update("DELETE FROM placement_analysis WHERE id=? AND user_id=?", id, owner) == 1;
    }
}
