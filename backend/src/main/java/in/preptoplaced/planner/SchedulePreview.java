package in.preptoplaced.planner;

import java.time.LocalDate;

/** A paused plan is forecast as if it resumed today. No saved values are changed. */
public record SchedulePreview(int dailyMinutes, LocalDate targetDate, int remainingMinutes,
                              long studyDays, long examDays, int loggedToday, long capacityMinutes,
                              long shortfallMinutes, Integer minimumDailyMinutes, LocalDate finish,
                              boolean onTrack, boolean paused) {}
