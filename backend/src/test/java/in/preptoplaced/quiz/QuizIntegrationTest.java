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

    @Test
    void scoresRealAnswersOnceAndIsolatesOwners() {
        UUID owner = student();
        UUID other = student();
        var attempt = quizzes.start(owner, "Java Backend Developer");
        UUID id = attempt.id();
        List<Integer> key = db.sql("""
                SELECT q.correct_index FROM quiz_question q JOIN verification_item i ON q.id=i.question_id
                WHERE i.verification_id=? ORDER BY i.position_no
                """).param(id).query(Integer.class).list();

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
