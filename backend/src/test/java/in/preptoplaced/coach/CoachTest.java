package in.preptoplaced.coach;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.ai.Library;
import in.preptoplaced.planner.PlanService;
import in.preptoplaced.planner.Profile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CoachTest {
    private final UUID id = UUID.randomUUID();
    private final Principal me = id::toString;
    private final Principal other = UUID.randomUUID()::toString;
    private JdbcTemplate db;
    private InterviewController interviews;
    private MentorController mentor;

    @BeforeEach
    void setup() throws IOException {
        var dataSource = new DriverManagerDataSource("jdbc:h2:mem:coach-" + id
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","");
        var scripts = new ResourceDatabasePopulator();
        for (String name : List.of("V1__accounts","V2__planner","V4__coach","V5__mentor_sources","V8__task_practice"))
            scripts.addScript(new ClassPathResource("db/migration/" + name + ".sql"));
        scripts.execute(dataSource);
        db = new JdbcTemplate(dataSource);
        db.update("INSERT INTO app_user(id,email,password_hash) VALUES(?,?,?)", id,id+"@example.org","placeholder");
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V10__mentor_sessions.sql")).execute(dataSource);
        var plans = new PlanService(db);
        plans.save(id,new Profile("Riya","BE","Computer Engineering",3,
                Map.of("Java",3),List.of("Backend"),List.of("Java Backend Developer"),60,
                "Internship",LocalDate.now().plusDays(60),List.of(),false));
        var json = JsonMapper.builder().build();
        var key = new PrivateText(Base64.getEncoder().encodeToString(new byte[32]),json);
        var offline = new GuidanceAi(json,"","");
        interviews = new InterviewController(db,plans,key,offline);
        mentor = new MentorController(db,key,plans,offline,new Library(db,false));
    }

    @Test
    void interviewIsScopedOrderedAndSurvivesReloads() {
        var attempt = interviews.start(me,new InterviewController.Start("Technical",""));
        UUID round = attempt.session().id();
        assertEquals("Transactions", attempt.question().topic());
        assertNull(interviews.history(other).stream().findFirst().orElse(null));
        assertThrows(ResponseStatusException.class,() -> interviews.attempt(other,round));
        assertThrows(ResponseStatusException.class,() -> interviews.answer(me,round,new InterviewController.Reply(2,"too early",false)));
        var answer = new InterviewController.Reply(1,"I use an atomic update because writes can conflict.",false);
        var second = interviews.answer(me,round,answer);
        assertEquals(4, second.session().points());
        assertThrows(ResponseStatusException.class,() -> interviews.answer(me,round,answer));
        assertEquals(second,interviews.attempt(me,round));
        interviews.answer(me,round,new InterviewController.Reply(2,"I debug.",false));
        var finished = interviews.answer(me,round,new InterviewController.Reply(3,"test",false));
        assertNull(finished.question());
        assertEquals(3,finished.answers().size());
        assertEquals(finished.session(),interviews.history(me).getFirst());
        interviews.delete(other,round);
        assertEquals(1,interviews.history(me).size());
        interviews.delete(me,round);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM coach_turn",Integer.class));
    }

    @Test
    void contextualMentorRetrievesLocalSourcesAndKeepsPrivateRepliesEncrypted() {
        String input = "Which skills am I missing?";
        var reply = mentor.ask(me,new MentorController.ChatInput(input,false));
        assertEquals("RULE_BASED",reply.source());
        assertTrue(reply.answer().contains("Java Backend Developer"));
        assertFalse(reply.sources().isEmpty());
        assertEquals(reply,mentor.history(me).getFirst());
        assertTrue(mentor.history(other).isEmpty());
        assertFalse(db.queryForObject("SELECT encrypted_exchange FROM coach_exchange",String.class).contains(input));
        var follow = mentor.ask(me,new MentorController.ChatInput("Tell me more",false));
        assertTrue(follow.answer().contains("Missing skills"));
        mentor.clear(other);
        assertEquals(2,mentor.history(me).size());
        db.update("DELETE FROM app_user WHERE id=?",id);
        assertTrue(mentor.history(me).isEmpty());
    }

    @Test
    void consentCoversOnlyApprovedTurnsAndCannotExposeAPrivateFollowUp() throws IOException {
        GuidanceAi provider = mock(GuidanceAi.class);
        Library library = mock(Library.class);
        when(provider.available()).thenReturn(true);
        when(provider.mentor(anyString(),any())).thenReturn(Optional.of(new GuidanceAi.Reply("Next task","studySchedule")));
        when(library.retrieve(anyString(),anyBoolean())).thenReturn(new Library.Retrieval(List.of(),"LOCAL"));
        var key = new PrivateText(Base64.getEncoder().encodeToString(new byte[32]),JsonMapper.builder().build());
        var service = new MentorController(db,key,new PlanService(db),provider,library);
        var secret = service.ask(me,new MentorController.ChatInput("ConfidentialX",false));
        var follow = service.ask(me,new MentorController.ChatInput("Tell me more",true));
        assertFalse(follow.consent());
        assertNull(secret.tool());
        verifyNoInteractions(provider);
        verify(library,times(2)).retrieve(anyString(),eq(false));
        var fresh = service.ask(me,new MentorController.ChatInput("What can I study?",true));
        assertEquals("GEMINI",fresh.source());
        assertEquals("studySchedule",fresh.tool());
        verify(library).retrieve(anyString(),eq(true));
        verify(provider).mentor(argThat(evidence -> evidence.contains("What can I study?")
                && !evidence.contains("ConfidentialX") && !evidence.contains("Riya")
                && !evidence.contains(id.toString())), any());
        assertEquals(fresh, service.history(me).getLast());
    }

    @Test
    void separateEncryptedConversationsScopeHistoryRetrievalAndCascades() throws IOException {
        var key = new PrivateText(Base64.getEncoder().encodeToString(new byte[32]),JsonMapper.builder().build());
        var sessions = new ConversationController(db,key);
        var provider = mock(GuidanceAi.class);
        when(provider.available()).thenReturn(true);
        when(provider.mentor(anyString(),any())).thenReturn(Optional.of(new GuidanceAi.Reply("Try again","readingsOnly")));
        var chat = new MentorController(db,key,new PlanService(db),provider,new Library(db,false));
        var a = sessions.create(me,new ConversationController.Name("Backend interview"));
        var b = sessions.create(me,new ConversationController.Name("Placement schedule"));
        assertTrue(sessions.sessions(other).isEmpty());
        assertEquals(2,sessions.sessions(me).size());
        assertThrows(ResponseStatusException.class, () -> sessions.create(me,new ConversationController.Name(" backend INTERVIEW ")));
        assertFalse(db.queryForObject("SELECT encrypted_title FROM coach_session WHERE id=?",String.class,a.id()).contains(a.title()));
        var first = chat.askIn(me,a.id(),new MentorController.ChatInput("Interview prep for UniqueA",true));
        chat.askIn(me,b.id(),new MentorController.ChatInput("Plan for UniqueB",true));
        chat.askIn(me,b.id(),new MentorController.ChatInput("Tell me more",true));
        verify(provider).mentor(argThat(e -> e.contains("Tell me more") && e.contains("UniqueB") && !e.contains("UniqueA")),any());
        assertTrue(chat.history(me).isEmpty());
        assertEquals(List.of(first),chat.conversation(me,a.id()));
        assertThrows(ResponseStatusException.class, () -> chat.conversation(other,a.id()));
        assertThrows(ResponseStatusException.class, () -> chat.askIn(other,a.id(),new MentorController.ChatInput("What next?",true)));
        assertThrows(ResponseStatusException.class, () -> sessions.delete(other,a.id()));
        chat.clear(me);
        assertEquals(2,chat.conversation(me,b.id()).size());
        sessions.delete(me,b.id());
        assertThrows(ResponseStatusException.class, () -> chat.conversation(me,b.id()));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM coach_exchange",Integer.class));
        db.update("DELETE FROM app_user WHERE id=?",id);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM coach_session",Integer.class));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM coach_exchange",Integer.class));
    }
}
