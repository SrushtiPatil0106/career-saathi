package in.preptoplaced.planner;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Only the two editable schedule fields are accepted. The server loads the student's work and exams. */
public record ScheduleChange(@Min(MIN_MINUTES) @Max(MAX_MINUTES) int dailyMinutes,
                             @NotNull LocalDate targetDate) {
    static final int MIN_MINUTES = 15;
    static final int MAX_MINUTES = 720;
}
