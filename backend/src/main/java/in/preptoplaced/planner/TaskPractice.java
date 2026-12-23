package in.preptoplaced.planner;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** The displayed date and remaining estimate protect against stale submissions. */
public record TaskPractice(@NotNull LocalDate date, @Min(1) @Max(720) int minutes,
                           @Min(1) @Max(720) int expectedRemaining) {}
