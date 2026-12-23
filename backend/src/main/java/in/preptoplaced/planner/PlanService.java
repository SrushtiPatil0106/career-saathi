package in.preptoplaced.planner;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class PlanService {
    private final JdbcTemplate db;

    public PlanService(JdbcTemplate db) { this.db = db; }

    private LocalDate today() { return LocalDate.now(ZoneId.of("Asia/Kolkata")); }

    // Serialise mutations for this student, including simultaneous first profile saves.
    private void lock(UUID user) {
        if (db.queryForList("select id from app_user where id=? for update", UUID.class,user).isEmpty())
            throw new ResponseStatusException(UNAUTHORIZED,"Unknown account.");
    }

    private String selected(UUID user) {
        return db.queryForList("select selected_career from student_profile where user_id=?",
                String.class,user).stream().findFirst().orElse(null);
    }

    private String requireProfile(UUID user) {
        String career = selected(user);
        if (career == null) throw new ResponseStatusException(CONFLICT,"Finish your profile first.");
        return career;
    }

    private Profile profile(UUID user) {
        var skills = new TreeMap<String,Integer>();
        db.query("select skill,proficiency from student_skill where user_id=?",rs -> {
            skills.put(rs.getString(1),rs.getInt(2));
        },user);
        var interests = db.queryForList("select interest from student_interest where user_id=? order by interest",String.class,user);
        var preferred = db.queryForList("select career from preferred_career where user_id=? order by career",String.class,user);
        var exams = db.queryForList("select exam_date from student_exam where user_id=? order by exam_date",LocalDate.class,user);
        return db.queryForObject("""
                select full_name,degree,branch,academic_year,daily_minutes,goals,target_date,paused
                from student_profile where user_id=?
                """, (r,n) -> new Profile(r.getString(1),r.getString(2),r.getString(3),r.getInt(4),
                skills,interests,preferred,r.getInt(5),r.getString(6),r.getObject(7,LocalDate.class),
                exams,r.getBoolean(8)),user);
    }

    public Map<String,Object> save(UUID user, Profile p) {
        lock(user);
        var data = new Curriculum(db);
        if (!data.skills.keySet().containsAll(p.skills().keySet()) || !data.paths.keySet().containsAll(p.preferred()))
            throw new ResponseStatusException(BAD_REQUEST,"Choose skills and careers from the catalogue.");
        var matches = data.ranked(p);
        String career = selected(user);
        if (p.targetDate().getYear() > 9999 || (p.targetDate().isBefore(today()) &&
                (career == null || !p.targetDate().equals(profile(user).targetDate()))))
            throw new ResponseStatusException(BAD_REQUEST,"Choose a target date from today onwards.");
        if (career == null) {
            career = matches.getFirst().path().name();
            db.update("""
                    insert into student_profile(user_id,full_name,degree,branch,academic_year,daily_minutes,
                    goals,target_date,paused,selected_career) values (?,?,?,?,?,?,?,?,?,?)
                    """,user,p.fullName(),p.degree(),p.branch(),p.year(),p.dailyMinutes(),
                    p.goals(),p.targetDate(),p.paused(),career);
        } else {
            db.update("""
                    update student_profile set full_name=?,degree=?,branch=?,academic_year=?,daily_minutes=?,
                    goals=?,target_date=?,paused=? where user_id=?
                    """,p.fullName(),p.degree(),p.branch(),p.year(),p.dailyMinutes(),p.goals(),p.targetDate(),p.paused(),user);
            for (String table : List.of("student_skill","preferred_career","student_interest","student_exam","career_recommendation"))
                db.update("delete from " + table + " where user_id=?",user);
        }
        p.skills().forEach((skill,level) -> db.update("insert into student_skill values (?,?,?)",user,skill,level));
        p.interests().stream().map(String::strip).distinct().forEach(i ->
                db.update("insert into student_interest values (?,?)",user,i));
        p.preferred().stream().distinct().forEach(c -> db.update("insert into preferred_career values (?,?)",user,c));
        p.exams().stream().distinct().forEach(day -> db.update("insert into student_exam values (?,?)",user,day));
        for (int i=0; i<3; i++) {
            var m = matches.get(i);
            db.update("insert into career_recommendation values (?,?,?,?,?)",user,m.path().name(),i+1,
                    ((List<?>)m.details().get("learned")).size(),m.path().required().size());
        }
        new Roadmap(db,user,career).adapt(data,p);
        return view(user,true);
    }

    public Map<String,Object> select(UUID user, String career) {
        lock(user);
        requireProfile(user);
        var data = new Curriculum(db);
        if (!data.paths.containsKey(career)) throw new ResponseStatusException(BAD_REQUEST,"Unknown career.");
        db.update("update student_profile set selected_career=? where user_id=?",career,user);
        new Roadmap(db,user,career).adapt(data,profile(user));
        return view(user,true);
    }

    public Map<String,Object> complete(UUID user, UUID task, boolean completed) {
        lock(user);
        var roadmap = new Roadmap(db,user,requireProfile(user));
        roadmap.setCompleted(task,completed,profile(user),today());
        return view(user,true);
    }

    private int loggedOn(UUID user, LocalDate date) {
        return db.queryForObject("""
                select coalesce(sum(minutes),0) from learning_activity where user_id=? and occurred_on=?
                """,Integer.class,user,date);
    }

    private void validateTarget(ScheduleChange change, LocalDate today) {
        if (change.targetDate().isBefore(today) || change.targetDate().getYear() > 9999)
            throw new ResponseStatusException(BAD_REQUEST,"Choose a target date from today onwards.");
    }

    @Transactional(readOnly = true)
    public SchedulePreview preview(UUID user, ScheduleChange change) {
        LocalDate date = today();
        validateTarget(change, date);
        Roadmap roadmap = new Roadmap(db, user, requireProfile(user));
        Profile current = profile(user);
        StudyCalendar calendar = new StudyCalendar(date, loggedOn(user, date), current.exams());
        return calendar.preview(change, roadmap.remainingMinutes(), current.paused());
    }

    public Map<String,Object> updateSchedule(UUID user, ScheduleChange change) {
        lock(user);
        requireProfile(user);
        validateTarget(change, today());
        // A timing change must not overwrite newer skills, exams or a pause from another tab.
        db.update("update student_profile set daily_minutes=?, target_date=? where user_id=?",
                change.dailyMinutes(), change.targetDate(), user);
        return view(user, true);
    }

    public Map<String,Object> practise(UUID user, UUID taskId, TaskPractice entry) {
        lock(user);
        var roadmap = new Roadmap(db,user,requireProfile(user));
        LocalDate date = today();
        if (entry.minutes() < 1) throw new ResponseStatusException(BAD_REQUEST,"Enter a positive number of minutes.");
        roadmap.practise(taskId, entry, profile(user), date, loggedOn(user, date));
        db.update("insert into learning_activity values (?,?,?,?)",UUID.randomUUID(),user,date,entry.minutes());
        return view(user,true);
    }

    public Map<String,Object> activity(UUID user, int minutes) {
        lock(user);
        requireProfile(user);
        LocalDate date = today();
        int alreadyLogged = loggedOn(user, date);
        if (minutes < 1 || minutes > 1440 - alreadyLogged)
            throw new ResponseStatusException(BAD_REQUEST,"Daily activity must fit within 24 hours.");
        db.update("insert into learning_activity values (?,?,?,?)",UUID.randomUUID(),user,date,minutes);
        return view(user,true);
    }

    @Transactional(readOnly = true)
    public Map<String,Object> snapshot(UUID user) {
        return view(user,false);
    }

    private Map<String,Object> view(UUID user, boolean persistDates) {
        LocalDate date = today();
        var data = new Curriculum(db);
        String career = selected(user);
        Profile p = career == null ? null : profile(user);
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("profile",p == null ? null : p.asMap());
        result.put("skills",List.copyOf(data.skills.keySet()));
        result.put("careers",data.ranked(p).stream().map(Curriculum.Match::details).toList());
        result.put("selected",career);
        Map<LocalDate,Integer> totals = new TreeMap<>();
        for (int day=6;day>=0;day--) totals.put(date.minusDays(day),0);
        db.query("""
                select occurred_on,sum(minutes) from learning_activity
                where user_id=? and occurred_on between ? and ? group by occurred_on
                """,rs -> { totals.put(rs.getObject(1,LocalDate.class),rs.getInt(2)); },user,date.minusDays(6),date);
        result.put("week",totals.entrySet().stream().map(e ->
                Map.of("date",e.getKey().toString(),"minutes",e.getValue())).toList());
        result.put("tasks",List.of());
        result.put("progress",0);
        result.put("nextId",null);
        result.put("finish",null);
        result.put("warning",null);
        if (career != null) new Roadmap(db,user,career).schedule(result,p,date,totals.get(date),persistDates);
        return result;
    }

    /** Narrow, owner-scoped context. Never send the entire map to a model. */
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<String,Object> context(UUID userId) {
        var snapshot = view(userId,false);
        Map<String,Object> context = new LinkedHashMap<>();
        for (String key : List.of("profile","selected","skills","progress"))
            context.put(key,snapshot.get(key));
        var paths = (List<Map<String,Object>>) snapshot.get("careers");
        var tasks = (List<Map<String,Object>>) snapshot.get("tasks");
        context.put("selectedCareer",paths.stream().filter(c -> c.get("name").equals(snapshot.get("selected")))
                .findFirst().orElse(null));
        context.put("nextTask",tasks.stream().filter(t -> t.get("id").equals(snapshot.get("nextId")))
                .findFirst().map(t -> {
                    var next = new LinkedHashMap<>(t);
                    var sessions = (List<StudyCalendar.Session>) next.remove("sessions");
                    next.put("minutes", sessions.getFirst().minutes());
                    return next;
                }).orElse(null));
        context.put("completedTasks",tasks.stream().filter(t -> Boolean.TRUE.equals(t.get("completed")))
                .map(t -> t.get("title")).toList());
        return context;
    }
}
