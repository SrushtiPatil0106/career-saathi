package in.preptoplaced.planner;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** The saved roadmap and the deadline preview use the same study-day arithmetic. */
final class StudyCalendar {
    private final LocalDate today;
    private final int logged;
    private final List<LocalDate> exams;
    private final boolean examToday;

    StudyCalendar(LocalDate today, int logged, List<LocalDate> exams) {
        this.today = today;
        this.logged = logged;
        this.exams = exams.stream().filter(d -> !d.isBefore(today)).distinct().sorted().toList();
        this.examToday = this.exams.contains(today);
    }

    private int leftToday(int daily) {
        return examToday ? 0 : Math.max(0, daily - logged);
    }

    /** One-based: the first minute of a task and the last minute may fall on different days. */
    LocalDate dateForMinute(int minute, int daily) {
        if (minute < 1) throw new IllegalArgumentException("Study minutes start at 1.");
        int afterToday = minute - leftToday(daily);
        if (afterToday <= 0) return today;
        LocalDate finish = today.plusDays(Math.ceilDiv(afterToday, daily));
        // Each skipped day can move the finish onto yet another exam.
        for (LocalDate exam : exams) {
            if (exam.isAfter(finish)) break;
            if (!exam.equals(today)) finish = finish.plusDays(1);
        }
        return finish;
    }

    record Session(LocalDate date, int minutes) {}

    /** Split a task at study-day boundaries, starting after all earlier unfinished tasks. */
    List<Session> sessions(int earlier, int work, int daily) {
        int todayBudget = leftToday(daily);
        var sessions = new ArrayList<Session>();
        while (work > 0) {
            int space = earlier < todayBudget ? todayBudget - earlier
                    : daily - (earlier - todayBudget) % daily;
            int minutes = Math.min(work, space);
            sessions.add(new Session(dateForMinute(earlier + 1, daily), minutes));
            earlier += minutes;
            work -= minutes;
        }
        return sessions;
    }

    private long capacity(int daily, long futureStudyDays) {
        return leftToday(daily) + futureStudyDays * daily;
    }

    // Capacity never decreases as the budget increases. Search whole minutes, including
    // cases where today's logged time exceeds a proposed budget or today is an exam.
    private Integer minimumDaily(int work, long futureStudyDays) {
        int low = ScheduleChange.MIN_MINUTES;
        int high = ScheduleChange.MAX_MINUTES;
        if (work == 0 || capacity(high, futureStudyDays) < work) return null;
        while (low < high) {
            int mid = (low + high) / 2;
            if (capacity(mid, futureStudyDays) >= work) high = mid;
            else low = mid + 1;
        }
        return low;
    }

    SchedulePreview preview(ScheduleChange change, int work, boolean paused) {
        int daily = change.dailyMinutes();
        LocalDate target = change.targetDate();
        long examDays = exams.stream().filter(day -> !day.isAfter(target)).count();
        long studyDays = ChronoUnit.DAYS.between(today, target) + 1 - examDays;
        long futureStudyDays = studyDays - (examToday ? 0 : 1);
        long available = capacity(daily, futureStudyDays);
        return new SchedulePreview(daily, target, work, studyDays, examDays, logged, available,
                Math.max(0, work - available), minimumDaily(work, futureStudyDays),
                work == 0 ? null : dateForMinute(work, daily), available >= work, paused);
    }
}
