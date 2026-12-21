package in.preptoplaced;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class HealthHttpTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    int port;

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
    }

    @Test
    void servesTheExactJsonContractOverHttp() throws Exception {
        var response = client.send(request("/api/v1/health").GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(json.readTree(response.body())).isEqualTo(json.readTree("""
                {"status":"UP","service":"preptoplaced"}
                """));
    }

    @Test
    void rejectsAnonymousWrites() throws Exception {
        var post = request("/api/v1/health").POST(HttpRequest.BodyPublishers.noBody()).build();
        assertThat(client.send(post, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
    }

    @Test
    void documentsHealthInOpenApi() throws Exception {
        var docs = client.send(request("/v3/api-docs").GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(docs.statusCode()).isEqualTo(200);
        assertThat(json.readTree(docs.body()).at("/info/title").asString()).isEqualTo("PrepToPlaced API");
        assertThat(json.readTree(docs.body()).at("/paths/~1api~1v1~1health/get").isObject()).isTrue();
    }
}
