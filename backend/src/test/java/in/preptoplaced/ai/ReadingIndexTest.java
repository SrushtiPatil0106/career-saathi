package in.preptoplaced.ai;

import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReadingIndexTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    @SuppressWarnings("unchecked")
    void batchRejectsWrongCountsDimensionsTypesEmptyVectorsAndRateLimits() throws Exception {
        var http = mock(HttpClient.class);
        HttpResponse<String> reply = mock(HttpResponse.class);
        when(http.send(any(),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenReturn(reply);
        when(reply.statusCode()).thenReturn(200);
        var model = new GeminiEmbeddings(http,JSON,"test-key");
        double[] v = new double[768];
        v[1] = 4;
        v[2] = 3;
        String valid = JSON.writeValueAsString(Map.of("embeddings",List.of(Map.of("values",v))));
        when(reply.body()).thenReturn(valid);
        var result = model.embed("test");
        assertEquals(0.8,result[1],0.00001);
        assertEquals(0.6,result[2],0.00001);
        assertThrows(IllegalStateException.class, () -> model.embed(List.of("a","b")));
        for (Object values : List.of(List.of(0.2), new double[768], Collections.nCopies(768,"1"))) {
            when(reply.body()).thenReturn(JSON.writeValueAsString(Map.of("embeddings", List.of(Map.of("values",values)))));
            assertThrows(IllegalStateException.class, () -> model.embed("q"));
        }
        when(reply.statusCode()).thenReturn(429);
        assertThrows(IllegalStateException.class, () -> model.embed("q"));
    }

    private static JdbcTemplate readings() {
        var db = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:lib-"+UUID.randomUUID()+";MODE=PostgreSQL;DB_CLOSE_DELAY=-1","sa",""));
        db.execute("create table mentor_source (title text, url text, lesson text)");
        db.execute("create table skill (name text, resource_url text, exercise text)");
        db.execute("insert into mentor_source values ('SQL','https://www.postgresql.org/','Write a join')");
        db.execute("insert into skill values ('Java','https://dev.java/','Implement a collection')");
        return db;
    }

    @Test
    void neuralMeaningCanFindAPassageEvenWithoutAnExactTermAndCachesOnlyReadings() {
        var model = mock(EmbeddingModel.class);
        var docs = List.of("title: Java | text: Implement a collection","title: SQL | text: Write a join");
        when(model.embed(docs)).thenReturn(List.of(new float[]{1,0}, new float[]{0,1}));
        when(model.embed(anyString())).thenReturn(new float[]{0,1});
        var lib = new Library(readings(),false,model);
        assertEquals("LOCAL",lib.retrieve("private",false).mode());
        verifyNoInteractions(model);
        var result = lib.retrieve("Combine rows",true);
        assertEquals("GEMINI_EMBEDDING",result.mode());
        assertEquals("SQL",result.documents().getFirst().get("title"));
        lib.retrieve("Another question",true);
        verify(model).embed(docs);
        verify(model).embed("task: search result | query: Combine rows");
        verify(model).embed("task: search result | query: Another question");
        verifyNoMoreInteractions(model);
        assertEquals("LOCAL",lib.retrieve("Java",false).mode());
        verifyNoMoreInteractions(model);
    }

    @Test
    void providerFailureBacksOffAndKeepsLocalReadingSearchWorking() {
        var model = mock(EmbeddingModel.class);
        when(model.embed(anyList())).thenThrow(new IllegalStateException("Rate limited"));
        var lib = new Library(readings(),false,model);
        for (int i = 0; i < 2; i++) {
            var result = lib.retrieve("SQL",true);
            assertEquals("LOCAL",result.mode());
            assertEquals("SQL",result.documents().getFirst().get("title"));
        }
        verify(model, times(1)).embed(anyList());
        verifyNoMoreInteractions(model);
    }
}
