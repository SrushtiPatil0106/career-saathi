package in.preptoplaced.planner;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class PlanServiceTest {
    private static final String JAVA = "Java Backend Developer";
    private final UUID student = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
    private PlanService service;
    private JdbcTemplate db;

    @BeforeEach
    void prepare() {
        var source = new DriverManagerDataSource(
                "jdbc:h2:mem:plan-" + student + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__accounts.sql"),
                new ClassPathResource("db/migration/V2__planner.sql"),
                new ClassPathResource("db/migration/V8__task_practice.sql")).execute(source);
        db = new JdbcTemplate(source);
        service = new PlanService(db);
        for (UUID user : List.of(student,other)) {
            db.update("insert into app_user(id,email,password_hash) values (?,?,?)",user,user + "@example.org","placeholder");
        }
    }

    private Profile profile(int minutes, boolean paused, List<LocalDate> exams) {
        return new Profile("Asha","B.Tech","Computer Engineering",2,Map.of("Java",3,"SQL",1),
                List.of("Backend"),List.of(JAVA),minutes,"Internship",today.plusDays(1),exams,paused);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String,Object>> tasks(Map<String,Object> view) {
        return (List<Map<String,Object>>)view.get("tasks");
    }

    @Test
    void rankingIsDeterministicAndCoverageCountsOnlyMetRequirements() {
        assertNull(service.snapshot(student).get("profile"));
        var view = service.save(student,profile(60,false,List.of()));
        assertEquals(JAVA,view.get("selected"));
        assertEquals(10,((List<?>)view.get("careers")).size());
        assertEquals(view.get("careers"),service.snapshot(student).get("careers"));
        var selected = (Map<?,?>)service.context(student).get("selectedCareer");
        assertEquals(List.of("Java"),selected.get("learned"));
        assertEquals(List.of("SQL"),selected.get("learning"));
        assertEquals(17,selected.get("coverage"));
        assertEquals(Math.ceilDiv((int)selected.get("minutes"), 60),selected.get("studyDays"));
        assertTrue(selected.get("practiceTip").toString().contains("internship"));
        assertTrue(selected.get("exercise").toString().contains("merge conflict"));
        assertEquals(tasks(view).stream().mapToInt(t -> (int)t.get("minutes")).sum(),selected.get("minutes"));
        assertEquals(3,db.queryForObject("select count(*) from career_recommendation",Integer.class));
    }

    @Test
    void dedicatedPlansPreserveCompletedWorkAndEnforceOwnersAndPrerequisites() {
        var view = service.save(student,profile(60,false,List.of()));
        service.save(other,profile(60,false,List.of()));
        var first = UUID.fromString((String)view.get("nextId"));
        var second = UUID.fromString((String)tasks(view).get(1).get("id"));
        assertEquals(404,assertThrows(ResponseStatusException.class,
                () -> service.complete(other,first,true)).getStatusCode().value());
        assertThrows(ResponseStatusException.class,() -> service.complete(student,second,true));
        var completed = service.complete(student,first,true);
        assertEquals(second.toString(),completed.get("nextId"));
        assertEquals(completed,service.complete(student,first,true));
        service.select(student,"Cloud Engineer");
        assertEquals(completed,service.select(student,JAVA));
        service.complete(student,second,true);
        assertThrows(ResponseStatusException.class,() -> service.complete(student,first,false));
        db.update("delete from app_user where id=?",student);
        assertEquals(1,db.queryForObject("select count(*) from roadmap",Integer.class));
        assertEquals(0,service.context(other).get("progress"));
    }

    @Test
    void reschedulingSkipsExamsAndUsesActualActivity() {
        var view = service.save(student,profile(60,false,List.of()));
        assertNotNull(view.get("warning"));
        var first = UUID.fromString((String)view.get("nextId"));
        var done = service.complete(student,first,true);
        var paused = service.save(student,profile(60,true,List.of()));
        assertNull(paused.get("finish"));
        assertNull(paused.get("nextId"));
        assertEquals(done.get("progress"),paused.get("progress"));
        var exam = service.save(student,profile(120,false,List.of(today)));
        assertEquals(today.plusDays(1).toString(),tasks(exam).get(1).get("date"));
        assertTrue(LocalDate.parse((String)exam.get("finish")).isBefore(LocalDate.parse((String)done.get("finish"))));
        assertEquals(done.get("progress"),exam.get("progress"));
        service.save(student,profile(60,false,List.of()));
        var logged = service.activity(student,60);
        assertNull(logged.get("nextId"));
        assertEquals(7,((List<?>)logged.get("week")).size());
        assertEquals(Map.of("date",today.toString(),"minutes",60),((List<?>)logged.get("week")).getLast());
        assertThrows(ResponseStatusException.class,() -> service.activity(student,1440));
    }

    @Test
    void deadlinePreviewDoesNotWriteAndApplyingItOnlyChangesTheOwnersTiming() {
        var proposed = new ScheduleChange(87, today.plusDays(6));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.preview(student, proposed)).getStatusCode().value());
        service.save(other, profile(90, false, List.of()));
        var first = service.save(student, profile(45, false, List.of(today.plusDays(1))));
        service.complete(student, UUID.fromString((String) first.get("nextId")), true);
        var before = service.activity(student, 24);
        var otherBefore = service.snapshot(other);
        var storedBefore = db.queryForList("select * from roadmap_task order by id");
        var trial = service.preview(student, proposed);
        assertEquals(24, trial.loggedToday());
        assertEquals(1, trial.examDays());
        assertEquals(6 * 87 - 24, trial.capacityMinutes());
        assertEquals(tasks(before).stream().filter(t -> !(boolean)t.get("completed"))
                .mapToInt(t -> (int)t.get("minutes")).sum(), trial.remainingMinutes());
        assertEquals(before, service.snapshot(student));
        assertEquals(storedBefore, db.queryForList("select * from roadmap_task order by id"));
        var saved = service.updateSchedule(student, proposed);
        assertEquals(trial.finish().toString(), saved.get("finish"));
        assertEquals(saved, service.snapshot(student));
        assertEquals(tasks(before).getFirst(), tasks(saved).getFirst());
        assertEquals(before.get("progress"), saved.get("progress"));
        assertEquals(before.get("week"), saved.get("week"));
        assertEquals(otherBefore, service.snapshot(other));
        var expectedProfile = new HashMap<>(profile(45, false, List.of(today.plusDays(1))).asMap());
        expectedProfile.put("dailyMinutes", 87);
        expectedProfile.put("targetDate", proposed.targetDate().toString());
        assertEquals(expectedProfile, saved.get("profile"));
    }

    @Test
    void applyingDailyMinutesDoesNotUnpauseOrReplaceExams() {
        service.save(student, profile(60, true, List.of(today)));
        var trial = new ScheduleChange(120, today.plusDays(5));
        assertNotNull(service.preview(student, trial).finish());
        var saved = service.updateSchedule(student, trial);
        assertNull(saved.get("finish"));
        assertNull(saved.get("nextId"));
        assertEquals(true, ((Map<?,?>)saved.get("profile")).get("paused"));
        assertEquals(List.of(today.toString()), ((Map<?,?>)saved.get("profile")).get("exams"));
        assertThrows(ResponseStatusException.class, () -> service.updateSchedule(student,
                new ScheduleChange(60, today.minusDays(1))));
        assertEquals(saved, service.snapshot(student));
    }

    @Test
    void partialPracticeUpdatesActivityForecastAndTheNextStudyBlockTogether() {
        var before = service.save(student,profile(20,false,List.of(today.plusDays(1))));
        var first = UUID.fromString((String)before.get("nextId"));
        var trial = new ScheduleChange(20, today.plusDays(8));
        int initialWork = service.preview(student,trial).remainingMinutes();
        assertEquals(List.of(new StudyCalendar.Session(today,20),new StudyCalendar.Session(today.plusDays(2),10)),
                tasks(before).getFirst().get("sessions"));
        var entry = new TaskPractice(today,12,30);
        var partial = service.practise(student,first,entry);
        assertEquals(partial,service.snapshot(student));
        var forecast = service.preview(student,trial);
        assertEquals(initialWork - 12, forecast.remainingMinutes());
        assertEquals(12, forecast.loggedToday());
        assertEquals(before.get("finish"),partial.get("finish"));
        assertEquals(18,tasks(partial).getFirst().get("remainingMinutes"));
        assertEquals(8,((Map<?,?>)service.context(student).get("nextTask")).get("minutes"));
        assertEquals(409,assertThrows(ResponseStatusException.class,
                () -> service.practise(student,first,entry)).getStatusCode().value());
        assertEquals(partial,service.snapshot(student));
        var paused = service.save(student,profile(40,true,List.of()));
        assertEquals(List.of(),tasks(paused).getFirst().get("sessions"));
        assertEquals(18,tasks(paused).getFirst().get("remainingMinutes"));
        assertThrows(ResponseStatusException.class, () -> service.practise(student,first,new TaskPractice(today,18,18)));
        service.save(student,profile(40,false,List.of()));
        var done = service.practise(student,first,new TaskPractice(today,18,18));
        assertEquals(true,tasks(done).getFirst().get("completed"));
        assertEquals(0,tasks(done).getFirst().get("remainingMinutes"));
        assertEquals(30,service.preview(student,trial).loggedToday());
        var reopened = service.complete(student,first,false);
        assertEquals(18,tasks(reopened).getFirst().get("remainingMinutes"));
        assertEquals(done.get("week"),reopened.get("week"));
    }

    @Test
    void practiceRequiresTheOwnersNextTaskAndAvailableTimeToday() {
        var plan = service.save(student,profile(15,false,List.of()));
        service.save(other,profile(15,false,List.of()));
        UUID first = UUID.fromString((String)plan.get("nextId"));
        UUID second = UUID.fromString((String)tasks(plan).get(1).get("id"));
        var valid = new TaskPractice(today,15,30);
        assertEquals(404,assertThrows(ResponseStatusException.class,
                () -> service.practise(other,first,valid)).getStatusCode().value());
        assertThrows(ResponseStatusException.class,() -> service.practise(student,second,valid));
        assertThrows(ResponseStatusException.class,() -> service.practise(student,first,new TaskPractice(today,16,30)));
        assertThrows(ResponseStatusException.class,() -> service.practise(student,first,new TaskPractice(today.minusDays(1),15,30)));
        service.save(student,profile(15,false,List.of(today)));
        assertThrows(ResponseStatusException.class, () -> service.practise(student,first,valid));
        assertEquals(0,db.queryForObject("select count(*) from learning_activity",Integer.class));
        service.save(student,profile(15,false,List.of()));
        var after = service.practise(student,first,valid);
        assertNull(after.get("nextId"));
        assertEquals(today.plusDays(1).toString(),tasks(after).getFirst().get("date"));
        assertThrows(ResponseStatusException.class, () -> service.practise(student,first,new TaskPractice(today,15,15)));
    }
}
