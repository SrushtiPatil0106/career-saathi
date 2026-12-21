package in.preptoplaced.ai;

import java.util.*;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

// A small, explainable local embedding. Each axis represents a topic and its common aliases.
@Service
@DependsOnDatabaseInitialization
public class Library {
    private static final String[] TOPICS = {
        "java jdk jvm collections oops oop corejava generics junit",
        "spring springboot backend rest api microservices jpa hibernate",
        "frontend web html css javascript typescript react vue angular accessibility",
        "fullstack mern node nodejs express",
        "sql database postgres postgresql joins mysql rdbms queries",
        "analyst analytics excel dashboard visualization powerbi tableau dax",
        "scientist statistics pandas python numpy science regression",
        "ml aiml machine learning tensorflow classification sklearn training",
        "genai generative llm llms prompt prompting rag gemini embeddings langchain",
        "cloud aws azure gcp iam serverless",
        "devops docker kubernetes k8s containers cicd pipeline deployment linux",
        "android kotlin compose mobile apk",
        "dsa algorithms structures complexity arrays trees sorting recursion",
        "resume cv internship internships hiring jobs placement applications",
        "interview interviews behavioral behavioural star hr",
        "git github version portfolio repository projects project"
    };
    private final JdbcTemplate db;
    private final List<Map<String,String>> sources;
    private boolean vector;

    private final ReadingIndex neural;

    @Autowired
    public Library(JdbcTemplate db, @Value("${CAREER_VECTOR_ENABLED:false}") boolean pg,
                   @Value("${CAREER_EMBEDDINGS_ENABLED:false}") boolean enabled,
                   @Value("${GEMINI_API_KEY:}") String key, ObjectMapper json) {
        this(db, pg, enabled && !key.isBlank() ? new GeminiEmbeddings(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build(), json, key.strip()) : null);
    }

    public Library(JdbcTemplate db, boolean pg) { this(db,pg,null); }

    Library(JdbcTemplate db, boolean enabled, EmbeddingModel model) {
        this.db = db;
        sources = db.query("""
            select title, url, lesson from mentor_source
            union all select name, resource_url, exercise from skill order by 1
            """, (r,i) -> Map.of("title",r.getString(1), "url", r.getString(2), "text", r.getString(3)));
        if (enabled) try {
            db.execute("CREATE TABLE IF NOT EXISTS guidance_vectors_v1 (title varchar(100) PRIMARY KEY, embedding vector(16) NOT NULL)");
            for (var s:sources) db.update("""
                    INSERT INTO guidance_vectors_v1(title,embedding) VALUES (?, CAST(? AS vector))
                    ON CONFLICT(title) DO UPDATE SET embedding=excluded.embedding
                    """, s.get("title"), Arrays.toString(embed(words(s.get("title")))));
            vector = true;
        } catch (DataAccessException e) {
            System.getLogger(Library.class.getName()).log(System.Logger.Level.WARNING,"pgvector unavailable, using local search");
        }
        neural = model == null ? null : new ReadingIndex(db,vector,model,sources);
    }

    public boolean neuralEnabled() { return neural != null; }
    public boolean pgEnabled() { return vector; }
    public int sourceCount() { return sources.size(); }

    private static Set<String> words(String value) {
        String cleaned = value.toLowerCase(Locale.ROOT).replaceAll("(full|front|back|spring)[ -]+(stack|end|boot)","$1$2")
                .replace("ci/cd","cicd").replace("power bi","powerbi").replace("résumé","resume");
        return new HashSet<>(Arrays.asList(cleaned.split("[^a-z0-9]+")));
    }
    static double[] embed(Set<String> keys) {
        double[] v = new double[TOPICS.length];
        for (int i=0;i<v.length;i++) for (String alias: TOPICS[i].split(" ")) if (keys.contains(alias)) v[i]++;
        double norm = Math.sqrt(Arrays.stream(v).map(x->x*x).sum());
        if (norm>0) for(int i=0;i<v.length;i++) v[i]/=norm;
        return v;
    }
    private Map<String,Double> similarities(double[] query) {
        Map<String,Double> scores = new HashMap<>();
        if (Arrays.stream(query).sum()==0) return scores;
        if (vector) try {
            db.query("SELECT title, 1-(embedding <=> CAST(? AS vector)) FROM guidance_vectors_v1", rs -> {
                double score=rs.getDouble(2);
                if (Double.isFinite(score)) scores.put(rs.getString(1),score);
            }, Arrays.toString(query));
            return scores;
        } catch (DataAccessException ignored) { scores.clear(); }
        for(var s:sources) {
            var doc = embed(words(s.get("title")));
            double dot=0;
            for(int k=0;k<query.length;k++) dot+=query[k]*doc[k];
            scores.put(s.get("title"),dot);
        }
        return scores;
    }

    @Transactional(propagation=Propagation.NOT_SUPPORTED)
    public List<Map<String,String>> search(String query) {
        return retrieve(query, false).documents();
    }

    public record Retrieval(List<Map<String,String>> documents, String mode) {}
    @Transactional(propagation=Propagation.NOT_SUPPORTED)
    public Retrieval retrieve(String query, boolean allowExternal) {
        if(query==null || query.isBlank()) return new Retrieval(List.of(), "LOCAL");
        String input = query.substring(0, Math.min(query.length(),4096));
        Map<String,Double> relevance = allowExternal && neural != null ? neural.search(input) : Map.of();
        var keys = words(input);
        var semantic = similarities(embed(keys));
        Map<Map<String,String>,Double> ranks = new LinkedHashMap<>();
        for(var s:sources) {
            String title=s.get("title");
            double score=5*semantic.getOrDefault(title,0.0);
            // Preserve exact technical terms while boosting semantically relevant readings.
            score += 12 * Math.max(0, relevance.getOrDefault(title,0.0) - 0.35);
            for(String k: words(title)) if(keys.contains(k)) score+=4;
            for(String k: words(s.get("text"))) if(k.length()>3 && keys.contains(k) &&
                    !Set.of("with","from","your","that","into","then","before","data","learn","about","what","using","have","will","which").contains(k)) score++;
            if (score>0.001) ranks.put(s,score);
        }
        var best = ranks.entrySet().stream().sorted(Map.Entry.<Map<String,String>,Double>comparingByValue().reversed())
                .limit(3).map(Map.Entry::getKey).toList();
        return new Retrieval(best, relevance.isEmpty() ? "LOCAL" : "GEMINI_EMBEDDING");
    }
}
