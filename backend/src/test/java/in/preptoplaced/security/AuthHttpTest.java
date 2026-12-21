package in.preptoplaced.security;

import java.time.LocalDate;
import java.time.ZoneId;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class AuthHttpTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient db;

    private HttpResponse<String> send(String method, String path, String body, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void separateSessionsCanBeRevokedAndDeletionCascades() throws Exception {
        var email = "tester-" + UUID.randomUUID() + "@example.org";
        var body = """
                {"email":"%s","password":"Example@1234"}
                """.formatted(email);
        assertThat(send("GET", "/me", null, null).statusCode()).isEqualTo(401);
        var created = send("POST", "/auth/register", body, null);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.headers().firstValue("Set-Cookie")).isEmpty();
        assertThat(created.headers().firstValue("Cache-Control").orElse("")).contains("no-store");
        var user = json.readTree(created.body());
        assertThat(user.path("email").asString()).isEqualTo(email);
        String firstToken = user.path("token").asString();

        UUID userId = db.sql("SELECT id FROM app_user WHERE email=?").param(email).query(UUID.class).single();
        String hash = db.sql("SELECT password_hash FROM app_user WHERE id=?").param(userId).query(String.class).single();
        assertThat(hash).startsWith("$2");
        assertThat(created.body()).doesNotContain(hash, "Example@1234");
        assertThat(send("POST", "/auth/register", body.replace(email, email.toUpperCase(Locale.ROOT)), null)
                .statusCode()).isEqualTo(409);
        assertThat(send("POST", "/auth/login", body.replace("1234", "abcd"), null).statusCode()).isEqualTo(401);
        var login = send("POST", "/auth/login", body, null);
        assertThat(login.statusCode()).isEqualTo(200);
        String secondToken = json.readTree(login.body()).path("token").asString();
        assertThat(secondToken).isNotEqualTo(firstToken);
        assertThat(send("GET", "/me", null, firstToken + "tampered").statusCode()).isEqualTo(401);
        assertThat(send("POST", "/auth/logout", null, firstToken).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/me", null, firstToken).statusCode()).isEqualTo(401);
        var current = send("GET", "/me", null, secondToken);
        assertThat(current.statusCode()).isEqualTo(200);
        assertThat(json.readTree(current.body()).path("email").asString()).isEqualTo(email);

        assertThat(send("DELETE", "/me", "{\"password\":\"WrongPass\"}", secondToken).statusCode()).isEqualTo(403);
        assertThat(send("DELETE", "/me", "{\"password\":\"Example@1234\"}", secondToken).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/me", null, secondToken).statusCode()).isEqualTo(401);
        assertThat(db.sql("SELECT COUNT(*) FROM auth_session WHERE user_id=?").param(userId).query(Long.class).single())
                .isZero();
        assertThat(db.sql("SELECT COUNT(*) FROM app_user WHERE id=?").param(userId).query(Long.class).single())
                .isZero();
    }

    @Test
    void previewAndApplyRequireAnOwnerAndValidateTiming() throws Exception {
        var target = LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(5);
        String change = """
                {"dailyMinutes":87,"targetDate":"%s"}
                """.formatted(target);
        var login = send("POST", "/auth/register", """
                {"email":"schedule-%s@example.org","password":"Example@1234"}
                """.formatted(UUID.randomUUID()), null);
        String token = json.readTree(login.body()).path("token").asString();
        for (String path : new String[]{"/plan/preview", "/plan/schedule"}) {
            String method = path.endsWith("preview") ? "POST" : "PUT";
            assertThat(send(method, path, change, null).statusCode()).isEqualTo(401);
            assertThat(send(method, path, change, token).statusCode()).isEqualTo(409);
            for (int invalid : new int[]{14, 721}) {
                assertThat(send(method, path, change.replace(":87,", ":" + invalid + ","), token).statusCode())
                        .isEqualTo(400);
            }
            assertThat(send(method, path, "{}", token).statusCode()).isEqualTo(400);
        }
        var initial = send("PUT", "/profile", """
                {"fullName":"Asha","degree":"B.Tech","branch":"CS","year":2,"skills":{"Java":2},
                "interests":[],"preferred":["Java Backend Developer"],"dailyMinutes":30,"goals":"",
                "targetDate":"%s","exams":[],"paused":false}
                """.formatted(target), token);
        assertThat(initial.statusCode()).isEqualTo(200);
        var preview = send("POST", "/plan/preview", change, token);
        assertThat(preview.statusCode()).isEqualTo(200);
        assertThat(preview.body()).doesNotContain("Asha", "password", "email");
        var report = json.readTree(preview.body());
        assertThat(report.path("targetDate").asString()).isEqualTo(target.toString());
        assertThat(report.path("capacityMinutes").asInt()).isEqualTo(6 * 87);
        assertThat(json.readTree(send("GET", "/plan", null, token).body())).isEqualTo(json.readTree(initial.body()));
        var applied = send("PUT", "/plan/schedule", change, token);
        assertThat(applied.statusCode()).isEqualTo(200);
        assertThat(json.readTree(applied.body()).path("finish")).isEqualTo(report.path("finish"));
        assertThat(json.readTree(applied.body()).at("/profile/dailyMinutes").asInt()).isEqualTo(87);
    }

    @Test
    void rejectsInvalidFieldsAndOverlongUtf8Passwords() throws Exception {
        assertThat(send("POST", "/auth/register", "{\"email\":\"bad\",\"password\":\"short\"}", null)
                .statusCode()).isEqualTo(400);
        String body = "{\"email\":\"oversize@example.org\",\"password\":\"" + "भ".repeat(25) + "\"}";
        assertThat(send("POST", "/auth/register", body, null).statusCode()).isEqualTo(400);
    }

    @Test
    void limitsRepeatedAttemptsEvenFromDifferentAddresses() {
        var limiter = new AuthThrottle();
        for (int i = 0; i < 10; i++) limiter.check("ip" + i, "same@example.org");
        assertThatThrownBy(() -> limiter.check("new", "same@example.org"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(429));
    }
}
