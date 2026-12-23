package in.preptoplaced.placement;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.planner.PlanService;
import java.security.Principal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectGeneratorTest {
    private final UUID owner = UUID.randomUUID();
    private final Principal me = owner::toString;
    private final GuidanceAi ai = mock(GuidanceAi.class);
    private final String valid = """
            {"title":"Campus bus tracker","problem":"Students need a reliable way to find the next bus.",
            "features":["List upcoming times","Filter stops by name"],
            "milestones":["Create a route table","Make a timetable endpoint","Test a route with no results"],
            "storage":"Use PostgreSQL for route and stop data."}
            """;
    private PlacementController controller;
    private JdbcTemplate db;

    @BeforeEach void prepare() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:projects-"+owner
                +";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","");
        var scripts = new ResourceDatabasePopulator();
        for (String name : List.of("V1__accounts","V2__planner","V3__placement","V8__task_practice","V9__job_preparation"))
            scripts.addScript(new ClassPathResource("db/migration/"+name+".sql"));
        scripts.execute(source);
        db = new JdbcTemplate(source);
        db.update("INSERT INTO app_user(id,email,password_hash) VALUES(?,?,?)",owner,owner+"@example.org","placeholder");
        db.update("INSERT INTO student_profile VALUES(?,'Student','BE','CS',2,30,'private goal',current_date,false,'Java Backend Developer')",owner);
        db.update("INSERT INTO student_skill VALUES(?,'Java',3)",owner);
        db.update("INSERT INTO student_interest VALUES(?,'private note')",owner);
        controller = new PlacementController(db,new PlanService(db),ai,new PlacementHistory(db));
    }

    @Test void everyCareerHasThreeDifferentProjectsAndPersonalisedMilestones() {
        var titles = new HashSet<String>();
        for (String role : db.queryForList("SELECT name FROM career_path",String.class)) {
            var s = new Comparison(role,List.of(),List.of(),Map.of(),List.of("Design"),30);
            for (var idea : ProjectBrief.recommend(s)) {
                assertTrue(titles.add(idea.title()));
                assertTrue(idea.milestones().getFirst().contains("30 minutes"));
                assertTrue(idea.milestones().getLast().contains("Sketch"));
            }
        }
        assertEquals(30,titles.size());
    }

    @Test void generatesOnlyAfterConsentAndStoresWithAuthenticatedOwner() {
        var fallback = controller.generate(me,new PlacementController.ProjectInput("Intermediate",false));
        assertFalse(fallback.saved());
        verifyNoInteractions(ai);
        when(ai.generate(anyString(),anyString())).thenReturn(Optional.of(valid));
        var result = controller.generate(me,new PlacementController.ProjectInput("Intermediate",true));
        verify(ai).generate(anyString(),argThat(s -> s.contains("Java Backend Developer") && !s.contains("private") && !s.contains(owner.toString())));
        assertTrue(result.saved());
        assertEquals("GEMINI",result.source());
        assertEquals("Campus bus tracker",result.project().title());
        assertEquals(List.of(result.project()),controller.projects(me).get("saved"));
        UUID other = UUID.randomUUID();
        db.update("INSERT INTO app_user(id,email,password_hash) VALUES(?,?,?)",other,other+"@example.org","placeholder");
        controller.save(other::toString,result.project().id(),new PlacementController.SaveInput(false));
        assertEquals(List.of(result.project()),controller.projects(me).get("saved"));
        db.update("DELETE FROM app_user WHERE id=?",owner);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM project_recommendation",Integer.class));
    }

    @Test void invalidAnswersAndUnavailableServicesCannotCreateSavedProjects() {
        for (String response : List.of("unexpected",valid+"{}",valid.replace("Campus bus tracker","https://test.example"),
                valid.replace("Campus bus tracker","Lab booking API"),valid.replace("features","other"),
                valid.replace("Test a route with no results","Create a route table"))) {
            when(ai.generate(anyString(),anyString())).thenReturn(Optional.of(response));
            var result = controller.generate(me,new PlacementController.ProjectInput("Intermediate",true));
            assertFalse(result.saved());
            assertEquals("RULE_BASED",result.source());
        }
        assertTrue(controller.projects(me).get("saved").isEmpty());
    }
}
