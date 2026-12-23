package in.preptoplaced.controller;

import java.time.*;
import java.util.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class InsightsControllerTest {
    private static final String JAVA = "Java Backend Developer";
    private final UUID student = UUID.randomUUID(), other = UUID.randomUUID();
    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
    private JdbcTemplate db;
    private InsightsController controller;

    @BeforeEach
    void prepare() {
        var source = new DriverManagerDataSource(
                "jdbc:h2:mem:insights-"+student+";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        var scripts = new ResourceDatabasePopulator();
        for (String name : List.of("V1__accounts","V2__planner","V4__coach","V6__quiz","V8__task_practice"))
            scripts.addScript(new ClassPathResource("db/migration/"+name+".sql"));
        scripts.execute(source);
        db = new JdbcTemplate(source);
        controller = new InsightsController(db);
        for (UUID id : List.of(student,other)) {
            db.update("INSERT INTO app_user(id,email,password_hash) VALUES(?,?,?)",id,id+"@example.org","placeholder");
            db.update("INSERT INTO student_profile VALUES(?, 'Riya','BE','Computer',3,60,'',?,false,?)",id,today,JAVA);
        }
    }

    @Test
    void attendanceAggregatesLogsAndRespectsDatesAndOwners() {
        db.update("UPDATE app_user SET created_at=? WHERE id=?",OffsetDateTime.now().minusDays(50),student);
        var sql = "INSERT INTO learning_activity VALUES(?,?,?,?)";
        db.update(sql,UUID.randomUUID(),student,today.minusDays(28),500);
        db.update(sql,UUID.randomUUID(),student,today.minusDays(27),5);
        db.update(sql,UUID.randomUUID(),student,today.minusDays(7),40);
        db.update(sql,UUID.randomUUID(),student,today,15);
        db.update(sql,UUID.randomUUID(),student,today,20);
        db.update(sql,UUID.randomUUID(),other,today,50);
        var weeks = controller.report(student::toString).weeks();
        assertEquals(List.of(5,0,40,35),weeks.stream().map(InsightsController.Week::minutes).toList());
        assertEquals(1,weeks.getLast().activeDays());
        var recent = controller.report(other::toString).weeks();
        assertEquals(1,recent.size());
        assertEquals(List.of(new InsightsController.Day(today,50)),recent.getFirst().days());
        assertThrows(ResponseStatusException.class, () -> controller.report(UUID.randomUUID()::toString));
    }

    void interview(UUID user, String career, int answers, int points, int ago) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO coach_interview(id,owner_id,career,interview_type,encrypted_questions) VALUES(?,?,?,'HR','hidden')",
                id,user,career);
        for (int i=1;i<=answers;i++) db.update("INSERT INTO coach_turn VALUES(?,?,?,'hidden',?,false)",
                id,i,points,OffsetDateTime.now().minusDays(ago));
    }

    @Test
    void onlyIncludesFinishedPracticeOnMyCurrentPath() {
        interview(student,JAVA,2,4,1);
        interview(other,JAVA,3,4,1);
        interview(student,"Cloud Engineer",3,4,1);
        for (int i=5;i>=0;i--) interview(student,JAVA,3,i%3,i);
        for (UUID id : List.of(student,other)) {
            UUID attempt = UUID.randomUUID();
            db.update("INSERT INTO skill_verification(id,user_id,career,submitted_at) VALUES(?,?,?,CURRENT_TIMESTAMP)",attempt,id,JAVA);
            for (int i=0;i<3;i++) db.update("INSERT INTO verification_item VALUES(?,?,?,?)",
                    attempt,i,i+1,i==1?2:0);
        }
        var report = controller.report(student::toString);
        assertEquals(List.of(3,0,6,3,0),report.interviews().get("HR").stream().map(InsightsController.Score::points).toList());
        assertEquals(List.of(new InsightsController.Score(today,2)),report.checks());
        assertEquals(List.of(new InsightsController.Topic("Java",1,1)),report.review());
    }
}
