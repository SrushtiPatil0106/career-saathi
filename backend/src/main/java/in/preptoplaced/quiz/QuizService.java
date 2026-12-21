package in.preptoplaced.quiz;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class QuizService {
    private final JdbcClient db;

    QuizService(JdbcClient db) {
        this.db = db;
    }

    record Question(String skill, String prompt, List<String> options) {}
    record Attempt(UUID id, String career, List<Question> questions) {}
    record Review(String skill, String prompt, String response, String expected,
                  boolean correct, String explanation, String resourceUrl) {}
    record Result(UUID id, String career, OffsetDateTime submittedAt, int correct, List<Review> reviews) {}
    record Summary(UUID id, String career, OffsetDateTime submittedAt, int correct) {}

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill check not found.");
    }

    @Transactional
    public Attempt start(UUID user, String career) {
        // Serialize starts for one student so refreshing the page resumes an unfinished check.
        db.sql("SELECT id FROM app_user WHERE id=? FOR UPDATE").param(user)
                .query(UUID.class).optional().orElseThrow(QuizService::missing);
        UUID id = db.sql("""
                SELECT id FROM skill_verification WHERE user_id=? AND career=? AND submitted_at IS NULL
                """).params(user, career).query(UUID.class).optional().orElseGet(() -> create(user, career));

        List<Question> questions = db.sql("""
                SELECT q.skill, q.prompt, q.choice_a, q.choice_b, q.choice_c
                FROM verification_item i JOIN quiz_question q ON q.id=i.question_id
                WHERE i.verification_id=? ORDER BY i.position_no
                """).param(id).query((rs, index) -> new Question(rs.getString("skill"), rs.getString("prompt"),
                        List.of(rs.getString("choice_a"), rs.getString("choice_b"), rs.getString("choice_c"))))
                .list();
        return new Attempt(id, career, questions);
    }

    private UUID create(UUID user, String career) {
        var pool = new ArrayList<>(db.sql("""
                SELECT q.id FROM quiz_question q JOIN career_skill s ON q.skill=s.skill
                WHERE s.career=? AND s.required_level IS NOT NULL
                """).param(career).query(Integer.class).list());
        if (pool.size() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a supported career.");
        }
        Collections.shuffle(pool);
        UUID id = UUID.randomUUID();
        db.sql("INSERT INTO skill_verification(id, user_id, career) VALUES (?, ?, ?)")
                .params(id, user, career).update();
        for (int i = 0; i < 3; i++) {
            db.sql("INSERT INTO verification_item(verification_id, position_no, question_id) VALUES (?, ?, ?)")
                    .params(id, i, pool.get(i)).update();
        }
        return id;
    }

    @Transactional
    public Result submit(UUID user, UUID id, List<Integer> answers) {
        boolean finished = db.sql("""
                SELECT submitted_at IS NOT NULL FROM skill_verification WHERE user_id=? AND id=? FOR UPDATE
                """).params(user, id).query(Boolean.class).optional().orElseThrow(QuizService::missing);
        if (finished) {
            var original = db.sql("""
                    SELECT answer_index FROM verification_item WHERE verification_id=? ORDER BY position_no
                    """).param(id).query(Integer.class).list();
            if (!original.equals(answers)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "These answers were already marked.");
            }
            return result(user, id);
        }
        for (int i = 0; i < 3; i++) {
            db.sql("UPDATE verification_item SET answer_index=? WHERE verification_id=? AND position_no=?")
                    .params(answers.get(i), id, i).update();
        }
        db.sql("UPDATE skill_verification SET submitted_at=CURRENT_TIMESTAMP WHERE id=? AND user_id=?")
                .params(id, user).update();
        return result(user, id);
    }

    public Result result(UUID user, UUID id) {
        var summary = db.sql("""
                SELECT career, submitted_at FROM skill_verification
                WHERE user_id=? AND id=? AND submitted_at IS NOT NULL
                """).params(user, id).query((rs, index) -> new Summary(id, rs.getString("career"),
                        rs.getObject("submitted_at", OffsetDateTime.class), 0))
                .optional().orElseThrow(QuizService::missing);

        List<Review> reviews = db.sql("""
                SELECT q.*, i.answer_index, s.resource_url FROM verification_item i
                JOIN quiz_question q ON q.id=i.question_id JOIN skill s ON s.name=q.skill
                WHERE i.verification_id=? ORDER BY i.position_no
                """).param(id).query((rs, row) -> {
            var options = List.of(rs.getString("choice_a"), rs.getString("choice_b"), rs.getString("choice_c"));
            int answer = rs.getInt("answer_index");
            int expected = rs.getInt("correct_index");
            return new Review(rs.getString("skill"), rs.getString("prompt"), options.get(answer),
                    options.get(expected), answer == expected, rs.getString("rationale"), rs.getString("resource_url"));
        }).list();
        int correct = (int) reviews.stream().filter(Review::correct).count();
        return new Result(id, summary.career(), summary.submittedAt(), correct, reviews);
    }

    public List<Summary> history(UUID user) {
        return db.sql("""
                SELECT v.id, v.career, v.submitted_at, SUM(CASE WHEN i.answer_index=q.correct_index THEN 1 ELSE 0 END) AS score
                FROM skill_verification v JOIN verification_item i ON v.id=i.verification_id
                JOIN quiz_question q ON q.id=i.question_id
                WHERE v.user_id=? AND v.submitted_at IS NOT NULL
                GROUP BY v.id, v.career, v.submitted_at ORDER BY v.submitted_at DESC LIMIT 20
                """).param(user).query((rs, row) -> new Summary(rs.getObject("id", UUID.class),
                        rs.getString("career"), rs.getObject("submitted_at", OffsetDateTime.class),
                        rs.getInt("score"))).list();
    }
}
