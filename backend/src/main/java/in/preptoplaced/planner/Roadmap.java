package in.preptoplaced.planner;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

/** A student's plan for one role. A simple prerequisite chain makes the next action unambiguous. */
final class Roadmap {
    private static final List<String> KINDS = List.of("Lesson","Practice","Mini project","Revision");
    private final JdbcTemplate db;
    private final UUID user;
    private final String career;
    private UUID id;

    Roadmap(JdbcTemplate db, UUID user, String career) {
        this.db = db;
        this.user = user;
        this.career = career;
        this.id = db.queryForList("select id from roadmap where user_id=? and career=?",UUID.class,user,career)
                .stream().findFirst().orElse(null);
    }

    private record Task(UUID id, String skill, String kind, String title, String instructions,
                        int minutes, LocalDate scheduled, LocalDate completed, String url, int practice) {
        int remaining() { return completed == null ? minutes - practice : 0; }
    }

    private List<Task> tasks() {
        return db.query("""
                select t.id,t.skill,t.kind,t.title,t.instructions,t.minutes,t.scheduled_on,t.completed_on,s.resource_url,t.practice_minutes
                from roadmap_task t join skill s on t.skill=s.name where t.roadmap_id=? order by t.position_no
                """,(r,n) -> new Task(r.getObject(1,UUID.class),r.getString(2),r.getString(3),
                r.getString(4),r.getString(5),r.getInt(6),r.getObject(7,LocalDate.class),
                r.getObject(8,LocalDate.class),r.getString(9),r.getInt(10)),id);
    }

    /** Keep stable task IDs and completed work when skills, availability or the selected role change. */
    void adapt(Curriculum data, Profile student) {
        if (id == null) {
            id = UUID.randomUUID();
            db.update("insert into roadmap values (?,?,?)",id,user,career);
        }
        var previous = new HashMap<String,Task>();
        for (Task t : tasks()) previous.put(t.skill + ":" + t.kind,t);
        int position = 0;
        for (var target : data.paths.get(career).required().entrySet()) {
            String skill = target.getKey();
            int gap = target.getValue() - student.skills().getOrDefault(skill,0);
            String exercise = data.skills.get(skill).exercise();
            List<String> titles = List.of("Explore " + skill, "Practise " + skill, exercise, "Review " + skill);
            List<String> instructions = List.of(
                    "Read the linked guide. Identify the concepts needed for this exercise and write a small example. " + exercise + ".",
                    exercise + ". Try a minimal example first, then check an edge case and note the result.",
                    exercise + ". Build a standalone demo for your " + career + " portfolio. Include setup steps and evidence of the result.",
                    "Recreate your " + skill + " example without notes. Explain a design choice, test one failure case and record what to revise.");
            for (int i=0; i<KINDS.size(); i++) {
                String kind = KINDS.get(i);
                position++;
                Task old = previous.get(skill + ":" + kind);
                if (old != null && old.completed != null) continue;
                if (gap <= 0) {
                    if (old != null) db.update("delete from roadmap_task where roadmap_id=? and id=?",id,old.id);
                } else if (old == null) {
                    db.update("""
                            insert into roadmap_task(id,roadmap_id,skill,kind,title,instructions,minutes,position_no)
                            values(?,?,?,?,?,?,?,?)
                            """,UUID.randomUUID(),id,skill,kind,titles.get(i),instructions.get(i),15*gap,position);
                } else {
                    // Keep an in-progress exercise's original estimate when proficiency changes.
                    db.update("update roadmap_task set minutes=?,position_no=? where roadmap_id=? and id=?",
                            old.practice > 0 ? old.minutes : 15*gap,position,id,old.id);
                }
            }
        }
    }

    void setCompleted(UUID taskId, boolean completed, Profile p, LocalDate today) {
        List<Task> tasks = tasks();
        Task task = tasks.stream().filter(t -> t.id.equals(taskId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Unknown task."));
        if ((task.completed != null) == completed) return;
        if (completed) {
            if (p.paused() || p.exams().contains(today))
                throw new ResponseStatusException(CONFLICT,"Resume the schedule or choose a study day.");
            if (!tasks.stream().filter(t -> t.completed == null).findFirst().orElseThrow().equals(task))
                throw new ResponseStatusException(CONFLICT,"Complete earlier requirements first.");
        } else if (tasks.subList(tasks.indexOf(task)+1,tasks.size()).stream().anyMatch(t -> t.completed != null)) {
            throw new ResponseStatusException(CONFLICT,"Undo later completed tasks first.");
        }
        db.update("update roadmap_task set completed_on=? where id=? and roadmap_id=?",
                completed ? today : null,taskId,id);
    }

    void practise(UUID taskId, TaskPractice entry, Profile p, LocalDate today, int logged) {
        List<Task> tasks = tasks();
        Task task = tasks.stream().filter(t -> t.id.equals(taskId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Unknown task."));
        if (p.paused() || p.exams().contains(today) || !entry.date().equals(today)
                || !task.equals(tasks.stream().filter(t -> t.completed == null).findFirst().orElse(null))
                || entry.expectedRemaining() != task.remaining() || entry.minutes() > task.remaining()
                || entry.minutes() > p.dailyMinutes() - logged)
            throw new ResponseStatusException(CONFLICT,"This session changed. Refresh the roadmap before recording time.");
        // Finishing records the date. Reopening restores the last unfinished block.
        if (entry.minutes() == task.remaining()) {
            db.update("update roadmap_task set completed_on=? where roadmap_id=? and id=?",today,id,taskId);
        } else {
            db.update("update roadmap_task set practice_minutes=practice_minutes+? where roadmap_id=? and id=?",
                    entry.minutes(),id,taskId);
        }
    }

    int remainingMinutes() {
        return db.queryForObject("""
                select coalesce(sum(minutes-practice_minutes),0) from roadmap_task
                where roadmap_id=? and completed_on is null
                """, Integer.class, id);
    }

    void schedule(Map<String,Object> result, Profile p, LocalDate today, int logged, boolean persist) {
        var tasks = tasks();
        int done = 0;
        var output = new ArrayList<Map<String,Object>>();
        var excluded = Set.copyOf(p.exams());
        StudyCalendar calendar = new StudyCalendar(today, logged, p.exams());
        int pendingMinutes = 0;
        for (Task t : tasks) {
            LocalDate start = t.completed;
            boolean ready = false;
            List<StudyCalendar.Session> sessions = List.of();
            if (t.completed != null) {
                done++;
            } else if (!p.paused()) {
                sessions = calendar.sessions(pendingMinutes, t.remaining(), p.dailyMinutes());
                start = sessions.getFirst().date();
                ready = pendingMinutes == 0 && start.equals(today);
                if (ready) result.put("nextId",t.id.toString());
                pendingMinutes += t.remaining();
            }
            if (persist && !Objects.equals(start,t.scheduled))
                db.update("update roadmap_task set scheduled_on=? where roadmap_id=? and id=?",start,id,t.id);
            Map<String,Object> task = new LinkedHashMap<>();
            task.put("id",t.id.toString());
            task.put("title",t.title);
            task.put("skill",t.skill);
            task.put("kind",t.kind);
            task.put("instructions",t.instructions);
            task.put("minutes",t.minutes);
            task.put("remainingMinutes",t.remaining());
            task.put("sessions",sessions);
            task.put("date",start == null ? null : start.toString());
            task.put("completed",t.completed != null);
            task.put("ready",ready);
            task.put("url",t.url);
            output.add(task);
        }
        result.put("tasks",output);
        result.put("progress",tasks.isEmpty() ? 100 : Math.round(100f * done / tasks.size()));
        LocalDate finish = pendingMinutes == 0 ? null : calendar.dateForMinute(pendingMinutes, p.dailyMinutes());
        if (finish != null) result.put("finish",finish.toString());
        if (tasks.isEmpty()) result.put("warning","Your reported skills meet every requirement. No catch-up tasks are needed.");
        else if (done < tasks.size()) {
            if (p.paused()) result.put("warning","The schedule is paused. Resume to see your new finish date.");
            else if (finish != null && finish.isAfter(p.targetDate()))
                result.put("warning","At " + p.dailyMinutes() + " minutes a day, excluding exams, the remaining work ends on "
                        + finish + ". Extend your target or increase your study time.");
            else if (excluded.contains(today)) result.put("warning","Exam day. Your next study session is scheduled after your exams.");
            else if (logged >= p.dailyMinutes()) result.put("warning","Daily study goal reached. Your remaining work starts on the next study day.");
        }
    }
}
