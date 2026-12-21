package in.preptoplaced.coach;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.planner.PlanService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InterviewQuestionsTest {
    private static final String JAVA = "Java Backend Developer";
    private static final String GENERATED = """
            Transactions|How would you prevent two students from reserving the same seat in a Java service?
            Debugging|Which checks would you use to find and fix the cause of duplicate bookings after a retry?
            Testing|How would you test a small SQL exercise with both valid and invalid inputs?
            """;
    private static final String PROPOSAL = "Proposed project: A timetable checker";

    @Test
    void repeatedRoundsRotateAcrossTenCareersAndAllModes() {
        var careers = List.of(JAVA,"Frontend Developer","Full Stack Developer","AI/ML Engineer",
                "Generative AI Developer","Data Analyst","Data Scientist","Cloud Engineer","DevOps Engineer",
                "Android Developer");
        var technical = new HashSet<String>();
        for (String career : careers) {
            for (String mode : List.of("Technical","HR","Project","Résumé")) {
                var prompts = new HashSet<String>();
                for (int i=0; i<3; i++) {
                    var local = Practice.create(mode,career,"College calendar","SQL",false,i);
                    assertEquals(3,local.questions().size());
                    assertEquals("RULE_BASED", local.questionSource());
                    assertEquals(local,Practice.create(mode,career,"College calendar","SQL",false,i+3));
                    assertNotEquals(local,Practice.create(mode,career,"College calendar","SQL",true,i));
                    if (mode.equals("Technical")) technical.add(local.questions().getFirst().topic());
                    for (var q : local.questions()) {
                        prompts.add(q.prompt());
                        assertFalse(q.example().isBlank());
                        assertEquals(4, q.criteria().size());
                    }
                }
                assertEquals(9,prompts.size());
            }
        }
        assertEquals(30,technical.size());
    }

    @Test
    void rejectBadBatchesAndPreserveLocalRubricAndExample() {
        var base = Practice.create("Technical",JAVA,"","SQL",false);
        for (var bad : List.of("",GENERATED.repeat(2), GENERATED.replace("Testing|","Wrong|"),
                GENERATED.replace("seat","seat?"),GENERATED.replace("seat","seat at www.invalid"),
                GENERATED.replace("seat","seat and email"),GENERATED.replace("How would you test a small SQL exercise with both valid and invalid inputs","How old is the Milky Way galaxy"))) {
            assertSame(base,InterviewQuestions.validate(bad,base,false));
        }
        var valid = InterviewQuestions.validate(GENERATED,base,false);
        assertEquals("GEMINI",valid.questionSource());
        for (int i=0;i<3;i++) {
            var before = base.questions().get(i);
            var after = valid.questions().get(i);
            assertNotEquals(before.prompt(),after.prompt());
            assertEquals(before.example(),after.example());
            assertEquals(before.criteria(),after.criteria());
        }
    }

    @Test
    void proposedProjectsStayHypothetical() {
        for (int i=0;i<3;i++) {
            var local = Practice.create("Project",JAVA,PROPOSAL,"SQL",false,i);
            assertTrue(local.questions().getFirst().prompt().contains(PROPOSAL));
            for (var q : local.questions()) {
                assertTrue(q.prompt().contains("would"));
                assertTrue(q.example().contains("would"));
            }
        }
        var local = Practice.create("Project",JAVA,PROPOSAL,"SQL",false);
        String questions = """
                Design|What would you design for a timetable checker?
                Debugging|What failure would you anticipate in a timetable?
                Evidence|How would you demonstrate that the checker solves the problem?
                """;
        assertEquals("GEMINI",InterviewQuestions.validate(questions,local,true).questionSource());
        assertSame(local,InterviewQuestions.validate(questions.replace("would you design","did you design"),local,true));
    }

    @Test
    void consentIsScopedToOneBatchAndOldQuestionsAreStillReadable() throws IOException {
        UUID id = UUID.randomUUID();
        var json = JsonMapper.builder().build();
        var legacy = json.readValue("{\"mode\":\"Technical\",\"detail\":\"\"}",InterviewController.Start.class);
        assertFalse(legacy.consent());
        var source = new DriverManagerDataSource("jdbc:h2:mem:rounds-"+id+
                ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","");
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__accounts.sql"),
                new ClassPathResource("db/migration/V4__coach.sql")).execute(source);
        var db = new JdbcTemplate(source);
        db.update("INSERT INTO app_user(id,email,password_hash) VALUES(?,?,?)",id,id+"@example.org","test");
        var plans = mock(PlanService.class);
        when(plans.context(id)).thenReturn(Map.of(
                "selected",JAVA, "profile",Map.of("fullName","ConfidentialRiya","skills",Map.of("Java",3)),
                "selectedCareer",Map.of("coverage",25,"missing",List.of("SQL")), "progress",0));
        var ai = mock(GuidanceAi.class);
        when(ai.available()).thenReturn(true);
        when(ai.generate(anyString(),anyString())).thenReturn(Optional.of(GENERATED)).thenReturn(Optional.of("malformed"));
        var vault = new PrivateText(Base64.getEncoder().encodeToString(new byte[32]),json);
        var service = new InterviewController(db,plans,vault,ai);
        var privateRound = service.start(id::toString,new InterviewController.Start("Résumé","ConfidentialBullet"));
        assertEquals("RULE_BASED",privateRound.questionSource());
        verifyNoInteractions(ai);
        var round = service.start(id::toString,new InterviewController.Start("Technical","IrrelevantDetail",true));
        assertEquals("GEMINI",round.questionSource());
        verify(ai).generate(anyString(),argThat(text -> text.contains("Transactions") &&
                !text.contains("Confidential") && !text.contains(id.toString()) && !text.contains("IrrelevantDetail")));
        assertEquals(round,service.attempt(id::toString,round.session().id()));
        var answer = service.answer(id::toString,round.session().id(),
                new InterviewController.Reply(1,"I use a transaction because updates can conflict.",false));
        assertEquals("GEMINI",answer.questionSource());
        assertEquals("RULE_BASED",answer.answers().getFirst().source());
        var next = service.start(id::toString,new InterviewController.Start("Technical","",true));
        assertEquals("RULE_BASED",next.questionSource());
        assertEquals("Pagination",next.question().topic());
        verify(ai,times(2)).generate(anyString(),anyString());
        var old = service.start(id::toString,legacy);
        var oldId = old.session().id();
        var oldSet = Practice.create("Technical",JAVA,"","SQL",false);
        db.update("UPDATE coach_interview SET encrypted_questions=? WHERE id=?",
                vault.seal(id+"/questions/"+oldId, Map.of("questions",oldSet.questions())),oldId);
        var restored = service.attempt(id::toString,oldId);
        assertEquals("RULE_BASED",restored.questionSource());
        assertEquals("Transactions",restored.question().topic());
    }
}
