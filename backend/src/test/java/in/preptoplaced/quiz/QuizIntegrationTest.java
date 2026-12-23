package in.preptoplaced.quiz;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class QuizIntegrationTest {
    @Autowired JdbcClient db;
    @Autowired QuizService quizzes;

    private UUID student() {
        UUID user = UUID.randomUUID();
        db.sql("INSERT INTO app_user(id, email, password_hash) VALUES (?, ?, ?)")
                .params(user, user + "@example.org", "disabled-test-account").update();
        return user;
    }

    @Test
    void allCareersHaveChecksWithoutAnswerKeys() throws Exception {
        var legacy = JsonMapper.builder().build().readValue("""
                {"career":"Java Backend Developer"}
                """, QuizController.Start.class);
        assertThat(legacy.retryMissed()).isFalse();
        UUID user = student();
        var names = db.sql("SELECT name FROM career_path").query(String.class).list();
        assertThat(names).hasSize(10);
        for (String name : names) {
            var attempt = quizzes.start(user, name);
            assertThat(attempt.questions()).hasSize(3);
            assertThat(JsonMapper.builder().build().writeValueAsString(attempt))
                    .doesNotContain("\"expected\"", "\"correct\"", "\"rationale\"");
            assertThat(quizzes.start(user, name)).isEqualTo(attempt);
        }
        assertThat(quizzes.history(user)).isEmpty();
    }

    private List<Integer> answerKey(UUID id) {
        return db.sql("""
                SELECT q.correct_index FROM quiz_question q JOIN verification_item i ON q.id=i.question_id
                WHERE i.verification_id=? ORDER BY i.position_no
                """).param(id).query(Integer.class).list();
    }

    @Test
    void retriesMissedSkillsWithADifferentQuestionAndShowsOwnerEvidence() {
        UUID owner = student();
        String career = "Java Backend Developer";
        var initial = quizzes.evidence(owner, career);
        assertThat(initial.unfinished()).isFalse();
        assertThat(initial.skills()).hasSize(6).allMatch(s -> s.answered() == 0 && s.latestCorrect() == null);
        var original = quizzes.start(owner, career);
        assertThat(quizzes.evidence(owner, career).unfinished()).isTrue();
        assertThat(quizzes.start(owner, career, true)).isEqualTo(original);
        var key = answerKey(original.id());
        quizzes.submit(owner, original.id(), List.of((key.get(0) + 1) % 3, key.get(1), key.get(2)));
        // CURRENT_TIMESTAMP may be the same across this test transaction.
        db.sql("UPDATE skill_verification SET submitted_at=? WHERE id=?")
                .params(java.time.OffsetDateTime.now().minusDays(1), original.id()).update();

        var report = quizzes.evidence(owner, career);
        var missed = original.questions().getFirst();
        assertThat(report.unfinished()).isFalse();
        assertThat(report.skills()).filteredOn(s -> Boolean.FALSE.equals(s.latestCorrect()))
                .singleElement().satisfies(s -> assertThat(s.skill()).isEqualTo(missed.skill()));
        assertThat(quizzes.evidence(student(), career)).isEqualTo(initial);
        assertThat(quizzes.evidence(owner, "Full Stack Developer").skills()).allMatch(s -> s.answered() == 0);
        var next = quizzes.start(owner, career, true);
        assertThat(next.questions()).extracting(QuizService.Question::skill).doesNotHaveDuplicates();
        assertThat(next.questions().getFirst().skill()).isEqualTo(missed.skill());
        assertThat(next.questions().getFirst().prompt()).isNotEqualTo(missed.prompt());
        quizzes.submit(owner, next.id(), answerKey(next.id()));
        var after = quizzes.evidence(owner, career);
        assertThat(after.skills()).noneMatch(s -> Boolean.FALSE.equals(s.latestCorrect()));
        assertThat(after.skills()).filteredOn(s -> s.skill().equals(missed.skill()))
                .singleElement().satisfies(s -> {
                    assertThat(s.answered()).isEqualTo(2);
                    assertThat(s.correct()).isEqualTo(1);
                    assertThat(s.latestCorrect()).isTrue();
                });
    }

    @Test
    void mixedRoundsCoverNewSkillsFirstAndEachRequiredSkillHasAlternatives() {
        assertThat(db.sql("""
                SELECT DISTINCT s.skill FROM career_skill s WHERE s.required_level IS NOT NULL
                AND (SELECT COUNT(DISTINCT q.prompt) FROM quiz_question q WHERE q.skill=s.skill) < 2
                """).query(String.class).list()).isEmpty();
        UUID user = student();
        var first = quizzes.start(user, "Java Backend Developer");
        quizzes.submit(user, first.id(), answerKey(first.id()));
        var second = quizzes.start(user, first.career());
        assertThat(second.questions()).extracting(QuizService.Question::skill)
                .doesNotContainAnyElementsOf(first.questions().stream().map(QuizService.Question::skill).toList());
        assertThatThrownBy(() -> quizzes.evidence(user, "no such role"))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode().value()).isEqualTo(400));
    }

    @Test
    void scoresRealAnswersOnceAndIsolatesOwners() {
        UUID owner = student();
        UUID other = student();
        var attempt = quizzes.start(owner, "Java Backend Developer");
        UUID id = attempt.id();
        List<Integer> key = answerKey(id);

        assertThatThrownBy(() -> quizzes.submit(other, id, key))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode().value()).isEqualTo(404));
        var answers = List.of(key.get(0), key.get(1), (key.get(2) + 1) % 3);
        var review = quizzes.submit(owner, id, answers);
        assertThat(review.correct()).isEqualTo(2);
        assertThat(review.reviews()).allMatch(item -> item.resourceUrl().startsWith("https://"));
        assertThat(quizzes.submit(owner, id, answers)).isEqualTo(review);
        assertThat(quizzes.history(owner)).singleElement().satisfies(item -> assertThat(item.correct()).isEqualTo(2));
        assertThat(quizzes.history(other)).isEmpty();
        assertThatThrownBy(() -> quizzes.result(other, id))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode().value()).isEqualTo(404));
        assertThatThrownBy(() -> quizzes.submit(owner, id, key))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode().value()).isEqualTo(409));
    }
}
