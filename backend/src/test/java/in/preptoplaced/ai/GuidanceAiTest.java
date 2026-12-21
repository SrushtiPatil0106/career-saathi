package in.preptoplaced.ai;

import java.util.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class GuidanceAiTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private final List<JsonNode> requests = new ArrayList<>();
    private final MentorTools plan = new MentorTools(45, false, "Practise joins", 36,
            List.of("one","two","three","four"), Map.of("Java",3),List.of("SQL"),List.of("JPA"));

    private String response(Object... parts) {
        return json.writeValueAsString(Map.of("candidates", List.of(Map.of("finishReason", "STOP",
                "content",Map.of("role","model","parts",List.of(parts))))));
    }

    private Object call(String name, Map<String, ?> args) {
        return Map.of("thoughtSignature","opaque","functionCall",Map.of("name", name,"args",args,"id","a"));
    }

    private String answer(String content) {
        return response(Map.of("thought",true,"text","discard"), Map.of("text",content));
    }

    private GuidanceAi fake(String... replies) {
        var queue = new ArrayDeque<>(List.of(replies));
        return new GuidanceAi(json,"fake-test-key","test-model",(uri,key,body,seconds) -> {
            assertTrue(uri.toString().endsWith("test-model:generateContent"));
            assertFalse(body.contains(key));
            requests.add(json.readTree(body));
            return queue.remove();
        });
    }

    @Test void modelChoosesOneReadOnlyViewAndReceivesOnlyThatResult() {
        var ai = fake(response(call("roadmapProgress",Map.of())),answer("{\"answer\":\"36% complete\"}"));
        var reply = ai.mentor("What have I finished?",plan).orElseThrow();
        assertEquals("roadmapProgress",reply.tool());
        assertEquals("36% complete",reply.answer());
        assertEquals(2,requests.size());
        var first = requests.getFirst();
        assertEquals(4,first.at("/tools/0/functionDeclarations").size());
        assertFalse(first.toString().contains("Practise joins"));
        assertFalse(first.toString().contains("four"));
        var second = requests.getLast();
        assertFalse(second.has("tools"));
        assertEquals("opaque",second.at("/contents/1/parts/0/thoughtSignature").asString());
        var result = second.at("/contents/2/parts/0/functionResponse");
        assertEquals("a",result.path("id").asString());
        assertEquals(36,result.at("/response/completionPercent").asInt());
        assertEquals(3,result.at("/response/completedTasks").size());
        assertFalse(result.toString().contains("Java"));
        assertFalse(result.toString().contains("Practise joins"));
    }

    @Test void unknownMultipleOrArgumentBearingCallsNeverRun() {
        var valid = call("skillGaps",Map.of());
        for (var invalid : List.of(response(call("deleteAccount",Map.of())),
                response(call("skillGaps",Map.of("userId","other"))),response(valid,valid))) {
            requests.clear();
            assertTrue(fake(invalid).mentor("Explain my plan",plan).isEmpty());
            assertEquals(1,requests.size());
        }
    }

    @Test void invalidAnswerOrTransportFailureFallsBackAndOtherFeaturesNeverUseTools() {
        assertTrue(fake(response(call("readingsOnly",Map.of())),answer("{\"answer\":\"ok\",\"bad\":1}"))
                .mentor("Explain",plan).isEmpty());
        assertTrue(fake().mentor("Explain",plan).isEmpty());
        var normal = fake(answer("{\"answer\":\"ok\"}"));
        assertEquals("ok",normal.generate("Explain","Career").orElseThrow());
        assertFalse(requests.getLast().has("tools"));
    }
}
