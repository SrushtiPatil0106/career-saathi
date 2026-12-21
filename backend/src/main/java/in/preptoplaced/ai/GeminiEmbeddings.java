package in.preptoplaced.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.*;
import tools.jackson.databind.ObjectMapper;

/** Spring AI adapter for the Gemini text batch endpoint. The API key never enters a URL. */
final class GeminiEmbeddings implements EmbeddingModel {
    static final int DIMENSIONS = 768;
    private static final String MODEL = "models/gemini-embedding-2";
    private static final URI ENDPOINT = URI.create(
            "https://generativelanguage.googleapis.com/v1beta/" + MODEL + ":batchEmbedContents");
    private final HttpClient http;
    private final ObjectMapper json;
    private final String key;

    GeminiEmbeddings(HttpClient http, ObjectMapper json, String key) {
        this.http = http;
        this.json = json;
        this.key = key;
    }

    @Override public int dimensions() { return DIMENSIONS; }
    @Override public float[] embed(Document document) { return embed(document.getText()); }

    @Override public EmbeddingResponse call(EmbeddingRequest request) {
        var texts = request.getInstructions();
        if (texts.isEmpty() || texts.size() > 100 || texts.stream().anyMatch(s -> s.isBlank() || s.length() > 5000))
            throw new IllegalArgumentException("Invalid embedding batch");
        var requests = texts.stream().map(text -> Map.of(
                "model", MODEL, "outputDimensionality", DIMENSIONS,
                "content", Map.of("parts", List.of(Map.of("text", text))))).toList();
        var req = HttpRequest.newBuilder(ENDPOINT)
                .timeout(Duration.ofSeconds(8))
                .header("x-goog-api-key", key)
                .header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of("requests", requests))))
                .build();
        try {
            var response = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body().length() > 3_000_000)
                throw new IllegalStateException("Embeddings unavailable");
            var rows = json.readTree(response.body()).path("embeddings");
            if (!rows.isArray() || rows.size() != texts.size()) throw invalid();
            var results = new ArrayList<Embedding>();
            for (var row : rows) {
                var values = row.path("values");
                if (!values.isArray() || values.size() != DIMENSIONS) throw invalid();
                float[] vector = new float[DIMENSIONS];
                double squaredLength = 0;
                for (int i = 0; i < DIMENSIONS; i++) {
                    var item = values.path(i);
                    if (!item.isNumber()) throw invalid();
                    double x = item.asDouble();
                    if (!Double.isFinite(x) || Math.abs(x) > 1e6) throw invalid();
                    vector[i] = (float)x;
                    squaredLength += x*x;
                }
                if (squaredLength < 1e-20) throw invalid();
                double norm = Math.sqrt(squaredLength);
                for (int i = 0; i < vector.length; i++) vector[i] /= norm;
                results.add(new Embedding(vector, results.size()));
            }
            return new EmbeddingResponse(results);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted");
        } catch (IOException e) {
            throw new IllegalStateException("Embedding service unavailable");
        }
    }

    private static IllegalStateException invalid() { return new IllegalStateException("Invalid embeddings"); }
}
