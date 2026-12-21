package in.preptoplaced.planner;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StudyCalendarTest {
    private final LocalDate today = LocalDate.of(2028, 2, 28);

    @Test
    void consecutiveExamsAndPartialTimeTodayAreCountedOnce() {
        var calendar = new StudyCalendar(today, 30, List.of(today.minusDays(1), today.plusDays(2),
                today.plusDays(1), today.plusDays(1), today.plusDays(5)));
        var result = calendar.preview(new ScheduleChange(60, today.plusDays(3)), 120, false);
        assertEquals(2, result.studyDays());
        assertEquals(2, result.examDays());
        assertEquals(90, result.capacityMinutes());
        assertEquals(30, result.shortfallMinutes());
        assertEquals(75, result.minimumDailyMinutes());
        assertFalse(result.onTrack());
        assertEquals(today.plusDays(4), result.finish());
        assertEquals(today, calendar.dateForMinute(30, 60));
        assertEquals(today.plusDays(3), calendar.dateForMinute(31, 60));
    }

    @Test
    void loggedTimeCannotConsumeAnotherDayAndPauseDoesNotHideHypotheticalFinish() {
        var calendar = new StudyCalendar(today, 115, List.of());
        var result = calendar.preview(new ScheduleChange(45, today.plusDays(1)), 45, true);
        assertEquals(45, result.capacityMinutes());
        assertEquals(45, result.minimumDailyMinutes());
        assertTrue(result.onTrack());
        assertTrue(result.paused());
        assertEquals(today.plusDays(1), result.finish());
    }

    @Test
    void noStudyDaysAndMaximumBudgetHaveExplicitLimits() {
        var exams = new StudyCalendar(today, 40, List.of(today, today.plusDays(1)));
        var impossible = exams.preview(new ScheduleChange(120, today.plusDays(1)), 30, false);
        assertEquals(0, impossible.studyDays());
        assertNull(impossible.minimumDailyMinutes());
        assertEquals(today.plusDays(2), impossible.finish());
        var free = new StudyCalendar(today, 10, List.of());
        assertEquals(720, free.preview(new ScheduleChange(720, today), 710, false).minimumDailyMinutes());
        assertNull(free.preview(new ScheduleChange(720, today), 711, false).minimumDailyMinutes());
        assertEquals(15, free.preview(new ScheduleChange(15, today), 1, false).minimumDailyMinutes());
        var done = free.preview(new ScheduleChange(60, today), 0, false);
        assertTrue(done.onTrack());
        assertNull(done.finish());
        assertNull(done.minimumDailyMinutes());
    }

    @Test
    void farFutureCapacityDoesNotOverflow() {
        var free = new StudyCalendar(today, 0, List.of());
        var result = free.preview(new ScheduleChange(720, LocalDate.of(9999,12,31)), 30, false);
        assertTrue(result.capacityMinutes() > 2_000_000_000L);
        assertEquals(15, result.minimumDailyMinutes());
    }

    @Test
    void forecastMatchesAnIndependentDayByDaySimulation() {
        var random = new Random(42);
        for (int i = 0; i < 300; i++) {
            int daily = random.nextInt(15, 721);
            int work = random.nextInt(1, 2001);
            int logged = random.nextInt(1441);
            LocalDate target = today.plusDays(random.nextInt(17));
            var exams = today.datesUntil(today.plusDays(30)).filter(day -> random.nextBoolean()).toList();
            var calendar = new StudyCalendar(today, logged, exams);
            var forecast = calendar.preview(new ScheduleChange(daily, target), work, false);
            int pending = work;
            LocalDate day = today;
            while (true) {
                if (!exams.contains(day)) pending -= day.equals(today) ? Math.max(0, daily - logged) : daily;
                if (pending <= 0) break;
                day = day.plusDays(1);
            }
            assertEquals(day, forecast.finish());
            assertEquals(!day.isAfter(target), forecast.onTrack());
            Integer min = forecast.minimumDailyMinutes();
            if (min == null) assertTrue(calendar.dateForMinute(work, 720).isAfter(target));
            else {
                assertFalse(calendar.dateForMinute(work, min).isAfter(target));
                if (min > 15) assertTrue(calendar.dateForMinute(work, min - 1).isAfter(target));
            }
        }
    }
}
