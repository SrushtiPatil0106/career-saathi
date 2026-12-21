package in.preptoplaced.placement;

import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Keep the external AI call outside of the transaction. Retain only curated skills and consent. */
@Repository
public class PlacementHistory {
    private final JdbcTemplate db;

    public PlacementHistory(JdbcTemplate db) {
        this.db = db;
    }

    public record Summary(UUID id, String career, OffsetDateTime createdAt, List<String> found, List<String> gaps) {}

    @Transactional
    public void recordComparison(UUID owner, String role, String kind, List<String> found, List<String> gaps, boolean consent) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO placement_analysis (id,user_id,kind,career,consent_at,notice_version,provider) VALUES(?,?,?,?,?,?,?)",
                id, owner, kind, role, consent ? OffsetDateTime.now() : null,
                consent ? kind + ("resume".equals(kind) ? "-review-v2" : "-review-v1") : null, consent ? "Google Gemini" : null);
        for (var item : found) db.update("INSERT INTO placement_skill VALUES(?,?,?)", id, item, "found");
        for (var item : gaps) db.update("INSERT INTO placement_skill VALUES(?,?,?)", id, item, "gap");
    }

    public List<Summary> history(UUID owner, String kind) {
        Map<UUID, Summary> reports = new LinkedHashMap<>();
        db.query("""
                SELECT a.id, a.career, a.created_at, s.status, s.skill_name
                FROM (SELECT id, career, created_at FROM placement_analysis
                      WHERE user_id=? AND kind=? ORDER BY created_at DESC LIMIT 10) a
                LEFT JOIN placement_skill s ON a.id=s.analysis_id
                ORDER BY a.created_at DESC, s.skill_name
                """, row -> {
            UUID id = row.getObject("id", UUID.class);
            if (!reports.containsKey(id)) {
                reports.put(id, new Summary(id, row.getString("career"), row.getObject("created_at", OffsetDateTime.class),
                        new ArrayList<>(), new ArrayList<>()));
            }
            if (row.getString("skill_name") != null) {
                var report = reports.get(id);
                var skills = "found".equals(row.getString("status")) ? report.found() : report.gaps();
                skills.add(row.getString("skill_name"));
            }
        }, owner, kind);
        return List.copyOf(reports.values());
    }

    public boolean remove(UUID owner, UUID id) {
        return db.update("DELETE FROM placement_analysis WHERE id=? AND user_id=?", id, owner) == 1;
    }
}
