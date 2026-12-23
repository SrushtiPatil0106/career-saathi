package in.preptoplaced.ai;

import java.util.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Run explicitly against an empty, disposable PostgreSQL database with pgvector installed. */
class PostgresUpgradeIT {
    @Test
    void upgradePreservesGeneralChatAndCachesOnlyPublicReadings() {
        var url = Objects.requireNonNull(System.getenv("TEST_POSTGRES_URL"), "Provide an empty test database");
        var ds = new DriverManagerDataSource(url, System.getenv("TEST_POSTGRES_USER"),
                System.getenv().getOrDefault("TEST_POSTGRES_PASSWORD",""));
        var db = new JdbcTemplate(ds);
        assertEquals(0,db.queryForObject("""
                SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=current_schema()
                """,Integer.class),"Refusing to run on a populated schema");
        db.execute("CREATE EXTENSION IF NOT EXISTS vector");
        Flyway.configure().dataSource(ds).target("6").load().migrate();
        UUID owner = UUID.randomUUID(), msg = UUID.randomUUID();
        db.update("INSERT INTO app_user(id,email,password_hash) VALUES (?,?,?)",owner,owner+"@example.org","test");
        db.update("INSERT INTO coach_exchange(id,owner_id,encrypted_exchange,opted_in) VALUES(?,?,?,?)",
                msg,owner,"unchanged-test-ciphertext",false);

        var flyway = Flyway.configure().dataSource(ds).load();
        flyway.migrate();
        flyway.validate();
        assertEquals("unchanged-test-ciphertext",db.queryForObject("""
                SELECT encrypted_exchange FROM coach_exchange
                WHERE owner_id=? AND session_id=? AND id=?
                """,String.class, owner,owner,msg));
        assertEquals(62,db.queryForObject("SELECT COUNT(*) FROM quiz_question",Integer.class));

        // Exercise the real SQL cosine operator twice, without credentials or external API requests.
        var model = mock(EmbeddingModel.class);
        when(model.embed(anyList())).thenAnswer(invocation -> {
            List<String> texts = invocation.getArgument(0);
            return texts.stream().map(text -> vector(text.startsWith("title: SQL joins |"))).toList();
        });
        when(model.embed(anyString())).thenReturn(vector(true));
        for (int startup=0;startup<2;startup++) {
            var library = new Library(db,true,model);
            assertTrue(library.pgEnabled());
            var match = library.retrieve("private-query",true);
            assertEquals("GEMINI_EMBEDDING",match.mode());
            assertEquals("SQL joins",match.documents().getFirst().get("title"));
            assertEquals(library.sourceCount(),db.queryForObject("""
                    SELECT COUNT(*) FROM gemini2_readings_v1 WHERE vector_dims(embedding)=768
                    """,Integer.class));
            assertEquals(0,db.queryForObject("""
                    SELECT COUNT(*) FROM gemini2_readings_v1 WHERE passage LIKE '%private-query%'
                    """,Integer.class));
        }
        verify(model,times(1)).embed(anyList());
        verify(model,times(2)).embed(anyString());
        db.update("DELETE FROM app_user WHERE id=?",owner);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM coach_exchange",Integer.class));
    }

    private static float[] vector(boolean relevant) {
        float[] v = new float[768];
        v[relevant ? 0 : 1] = 1;
        return v;
    }
}
