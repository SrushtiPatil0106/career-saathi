package in.preptoplaced.quiz;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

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

    record Skill(String skill, long answered, long correct, Boolean latestCorrect, String resourceUrl) {}
    record Evidence(String career, boolean unfinished, List<Skill> skills) {}
    private record Topic(Skill evidence, OffsetDateTime lastAnswered, Integer lastQuestion) {}

    private Optional<UUID> unfinished(UUID user, String career) {
        return db.sql("""
                SELECT id FROM skill_verification WHERE user_id=? AND career=? AND submitted_at IS NULL
                """).params(user, career).query(UUID.class).optional();
    }

    @Transactional(readOnly = true)
    public Evidence evidence(UUID user, String career) {
        var skills = topics(user, career).stream().map(Topic::evidence).toList();
        return new Evidence(career, unfinished(user, career).isPresent(), skills);
    }

    // Rank within this student's career BEFORE joining the catalogue. A missing row means
    // "untried", which must stay distinct from an incorrect answer in the report.
    private List<Topic> topics(UUID user, String career) {
        var topics = db.sql("""
                SELECT s.skill, k.resource_url, a.question_id, a.submitted_at, a.was_correct, a.total, a.hits
                FROM career_skill s JOIN skill k ON k.name=s.skill
                LEFT JOIN (
                    SELECT q.skill, i.question_id, v.submitted_at, i.answer_index=q.correct_index AS was_correct,
                        ROW_NUMBER() OVER (PARTITION BY q.skill ORDER BY v.submitted_at DESC, v.id DESC) AS seq,
                        COUNT(*) OVER (PARTITION BY q.skill) AS total,
                        SUM(CASE WHEN i.answer_index=q.correct_index THEN 1 ELSE 0 END)
                            OVER (PARTITION BY q.skill) AS hits
                    FROM skill_verification v JOIN verification_item i ON i.verification_id=v.id
                    JOIN quiz_question q ON q.id=i.question_id
                    WHERE v.user_id=? AND v.career=? AND v.submitted_at IS NOT NULL
                ) a ON a.skill=s.skill AND a.seq=1
                WHERE s.career=? AND s.required_level IS NOT NULL ORDER BY s.position_no
                """).params(user, career, career).query((rs, n) -> new Topic(
                new Skill(rs.getString("skill"), rs.getLong("total"), rs.getLong("hits"),
                        rs.getObject("was_correct", Boolean.class), rs.getString("resource_url")),
                rs.getObject("submitted_at", OffsetDateTime.class), rs.getObject("question_id", Integer.class))).list();
        if (topics.size() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a supported career.");
        }
        return topics;
    }

    @Transactional
    public Attempt start(UUID user, String career) {
        return start(user, career, false);
    }

    @Transactional
    public Attempt start(UUID user, String career, boolean retryMissed) {
        // Never overwrite an active round, even if a second tab requests a different mode.
        db.sql("SELECT id FROM app_user WHERE id=? FOR UPDATE").param(user)
                .query(UUID.class).optional().orElseThrow(QuizService::missing);
        UUID id = unfinished(user, career).orElseGet(() -> create(user, career, retryMissed));

        List<Question> questions = db.sql("""
                SELECT q.skill, q.prompt, q.choice_a, q.choice_b, q.choice_c
                FROM verification_item i JOIN quiz_question q ON q.id=i.question_id
                WHERE i.verification_id=? ORDER BY i.position_no
                """).param(id).query((rs, index) -> new Question(rs.getString("skill"), rs.getString("prompt"),
                        List.of(rs.getString("choice_a"), rs.getString("choice_b"), rs.getString("choice_c"))))
                .list();
        return new Attempt(id, career, questions);
    }

    private UUID create(UUID user, String career, boolean retryMissed) {
        var pool = new ArrayList<>(topics(user, career));
        // Randomise ties, then prefer the least recently checked skills. In a retry round
        // put the latest misses first and use the same rotation to fill remaining slots.
        Collections.shuffle(pool);
        pool.sort(Comparator.comparing((Topic topic) ->
                        retryMissed && Boolean.FALSE.equals(topic.evidence().latestCorrect())).reversed()
                .thenComparing(Topic::lastAnswered, Comparator.nullsFirst(Comparator.naturalOrder())));

        var bank = db.sql("""
                SELECT q.skill, q.id FROM quiz_question q JOIN career_skill s ON s.skill=q.skill
                WHERE s.career=? AND s.required_level IS NOT NULL
                """).param(career).query((rs, n) -> Map.entry(rs.getString(1), rs.getInt(2))).list()
                .stream().collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
        UUID id = UUID.randomUUID();
        db.sql("INSERT INTO skill_verification(id, user_id, career) VALUES (?, ?, ?)")
                .params(id, user, career).update();
        for (int i = 0; i < 3; i++) {
            var topic = pool.get(i);
            var choices = new ArrayList<>(bank.get(topic.evidence().skill()));
            if (choices.size() > 1) choices.remove(topic.lastQuestion());
            Collections.shuffle(choices);
            db.sql("INSERT INTO verification_item(verification_id, position_no, question_id) VALUES (?, ?, ?)")
                    .params(id, i, choices.getFirst()).update();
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
