package in.preptoplaced.controller;

import java.security.Principal;
import java.time.*;
import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** A read-only view. Study time belongs to the student, practice results to a particular path. */
@RestController
public class InsightsController {
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private final JdbcTemplate db;

    public InsightsController(JdbcTemplate db) { this.db = db; }

    public record Day(LocalDate date, int minutes) {}
    public record Week(List<Day> days, int minutes, long activeDays) {}
    public record Score(LocalDate date, int points) {}
    public record Topic(String skill, int missed, int attempts) {}
    public record Report(String career, List<Week> weeks, List<Score> checks, List<Topic> review,
                         Map<String,List<Score>> interviews) {}

    @GetMapping("/api/v1/insights")
    @Transactional(readOnly = true)
    public Report report(Principal principal) {
        UUID student = UUID.fromString(principal.getName());
        record Account(String career, LocalDate joined) {}
        Account account = db.query("""
                SELECT p.selected_career, u.created_at FROM app_user u JOIN student_profile p ON p.user_id=u.id
                WHERE u.id=?
                """, (rs,n) -> new Account(rs.getString(1), rs.getTimestamp(2).toInstant().atZone(INDIA).toLocalDate()),
                student).stream().findFirst().orElseThrow(() ->
                new ResponseStatusException(HttpStatus.CONFLICT, "Finish your profile first."));

        // These rows contain aggregate marks and topic names only. Never decrypt answers for analytics.
        var checks = new LinkedHashMap<UUID,Score>();
        var review = new HashMap<String,Topic>();
        db.query("""
                SELECT v.id, v.submitted_at, q.skill, i.answer_index=q.correct_index AS correct
                FROM (SELECT id, submitted_at FROM skill_verification
                      WHERE user_id=? AND career=? AND submitted_at IS NOT NULL
                      ORDER BY submitted_at DESC, id DESC LIMIT 5) v
                JOIN verification_item i ON i.verification_id=v.id
                JOIN quiz_question q ON q.id=i.question_id
                ORDER BY v.submitted_at, v.id, i.position_no
                """, rs -> {
            UUID id = rs.getObject(1, UUID.class);
            LocalDate date = rs.getTimestamp(2).toInstant().atZone(INDIA).toLocalDate();
            String skill = rs.getString(3);
            boolean hit = rs.getBoolean(4);
            checks.merge(id, new Score(date,hit ? 1 : 0),
                    (a,b) -> new Score(a.date(),a.points()+b.points()));
            review.merge(skill, new Topic(skill,hit ? 0 : 1,1),
                    (a,b) -> new Topic(skill,a.missed()+b.missed(),a.attempts()+1));
        },student,account.career());
        var missed = review.values().stream().filter(t -> t.missed()>0)
                .sorted(Comparator.comparingInt(Topic::missed).reversed().thenComparing(Topic::skill)).toList();

        Map<String,List<Score>> interviews = new TreeMap<>();
        db.query("""
                SELECT interview_type, finished, points FROM (
                    SELECT i.interview_type, MAX(t.answered_at) AS finished, SUM(t.points) AS points,
                           ROW_NUMBER() OVER (PARTITION BY i.interview_type ORDER BY MAX(t.answered_at) DESC, i.id DESC) AS position_no
                    FROM coach_interview i JOIN coach_turn t ON t.interview_id=i.id
                    WHERE i.owner_id=? AND i.career=?
                    GROUP BY i.id, i.interview_type HAVING COUNT(*)=3
                ) recent WHERE position_no<=5 ORDER BY position_no DESC
                """, rs -> {
            var day = rs.getTimestamp(2).toInstant().atZone(INDIA).toLocalDate();
            interviews.computeIfAbsent(rs.getString(1),k -> new ArrayList<>()).add(new Score(day, rs.getInt(3)));
        }, student, account.career());
        return new Report(account.career(), studyWeeks(student,account.joined()), List.copyOf(checks.values()), missed, interviews);
    }

    private List<Week> studyWeeks(UUID student, LocalDate joined) {
        LocalDate today = LocalDate.now(INDIA);
        var totals = new HashMap<LocalDate,Integer>();
        db.query("""
                SELECT occurred_on, SUM(minutes) FROM learning_activity
                WHERE user_id=? AND occurred_on BETWEEN ? AND ? GROUP BY occurred_on
                """, rs -> { totals.put(rs.getObject(1,LocalDate.class),rs.getInt(2)); },
                student,today.minusDays(27),today);
        var weeks = new ArrayList<Week>();
        for (int offset = 27; offset>=0; offset-=7) {
            LocalDate start = today.minusDays(offset);
            var days = start.datesUntil(start.plusDays(7)).filter(d -> !d.isBefore(joined))
                    .map(d -> new Day(d,totals.getOrDefault(d,0))).toList();
            if (!days.isEmpty()) weeks.add(new Week(days, days.stream().mapToInt(Day::minutes).sum(),
                    days.stream().filter(d -> d.minutes()>0).count()));
        }
        return weeks;
    }
}
