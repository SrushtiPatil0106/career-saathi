package in.preptoplaced.ai;

import java.util.*;
import java.util.concurrent.Semaphore;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The shared corpus contains only public material. A query lives in the request
 * and is passed as a bound value to the similarity SELECT, never to an INSERT.
 */
final class ReadingIndex {
    private static final String TABLE = "gemini2_readings_v1";
    private final JdbcTemplate db;
    private final EmbeddingModel model;
    private final Map<String,String> readings = new LinkedHashMap<>();
    private final Semaphore slot = new Semaphore(1);
    private Map<String,float[]> local;
    private boolean pg;
    private long windowStart, retryAfter;
    private int calls;

    ReadingIndex(JdbcTemplate db, boolean usePg, EmbeddingModel model, List<Map<String,String>> sources) {
        this.db = db;
        this.model = model;
        for (var s : sources)
            readings.put(s.get("title"), "title: " + s.get("title") + " | text: " + s.get("text"));
        if (usePg) try {
            // Optional, rebuildable pgvector cache. Neither H2 nor the core schema needs the extension.
            db.execute("CREATE TABLE IF NOT EXISTS " + TABLE + """
                     (title varchar(100) PRIMARY KEY, passage text NOT NULL, embedding vector(768) NOT NULL)
                    """);
            pg = true;
        } catch (DataAccessException e) { pg = false; }
    }

    Map<String,Double> search(String query) {
        if (!slot.tryAcquire()) return Map.of();
        try {
            long now = System.currentTimeMillis();
            if (now < retryAfter) return Map.of();
            if (now - windowStart >= 60_000) { windowStart = now; calls = 0; }
            if (++calls > 8) return Map.of();
            if (local == null) loadPublicReadings();
            float[] q = model.embed("task: search result | query: " + query);
            if (pg) try {
                var scores = new HashMap<String,Double>();
                db.query("SELECT title, passage, 1-(embedding <=> CAST(? AS vector)) FROM " + TABLE,
                        rs -> {
                            String title = rs.getString(1);
                            if (rs.getString(2).equals(readings.get(title))) scores.put(title, rs.getDouble(3));
                        }, Arrays.toString(q));
                if (scores.size() == readings.size()) return scores;
            } catch (DataAccessException e) { pg = false; }
            var scores = new HashMap<String,Double>();
            local.forEach((title, doc) -> {
                double similarity = 0;
                for (int i=0; i<q.length; i++) similarity += q[i]*doc[i];
                scores.put(title, similarity);
            });
            return scores;
        } catch (RuntimeException failure) {
            // Timeouts, rate limits and invalid vectors must not interrupt local guidance.
            retryAfter = System.currentTimeMillis() + 60_000;
            return Map.of();
        } finally { slot.release(); }
    }

    private void loadPublicReadings() {
        var vectors = new HashMap<String,float[]>();
        if (pg) try {
            db.query("SELECT title, passage, embedding::text FROM " + TABLE, rs -> {
                String title = rs.getString(1);
                if (rs.getString(2).equals(readings.get(title))) {
                    String raw = rs.getString(3);
                    String[] pieces = raw.substring(1,raw.length()-1).split(",");
                    float[] v = new float[GeminiEmbeddings.DIMENSIONS];
                    if (pieces.length != v.length) return;
                    for (int i=0; i<v.length; i++) v[i] = Float.parseFloat(pieces[i]);
                    vectors.put(title,v);
                }
            });
        } catch (DataAccessException | NumberFormatException e) { pg = false; vectors.clear(); }
        var missing = readings.keySet().stream().filter(k -> !vectors.containsKey(k)).toList();
        if (!missing.isEmpty()) {
            List<float[]> batch = model.embed(missing.stream().map(readings::get).toList());
            for (int i=0; i<missing.size(); i++) vectors.put(missing.get(i),batch.get(i));
            if (pg) try {
                db.batchUpdate("INSERT INTO " + TABLE + """
                         (title,passage,embedding) VALUES (?, ?, CAST(? AS vector))
                        ON CONFLICT (title) DO UPDATE SET passage=excluded.passage, embedding=excluded.embedding
                        """, missing.stream().map(t -> new Object[]{t, readings.get(t),
                                Arrays.toString(vectors.get(t))}).toList());
            } catch (DataAccessException e) { pg = false; }
        }
        local = Map.copyOf(vectors);
    }
}
