package in.preptoplaced.planner;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.*;

public record Profile(
        @NotBlank @Size(max=120) String fullName,
        @NotBlank @Size(max=120) String degree,
        @NotBlank @Size(max=120) String branch,
        @Min(1) @Max(8) int year,
        @NotNull @Size(max=100) Map<@NotBlank String,@NotNull @Min(1) @Max(4) Integer> skills,
        @NotNull @Size(max=30) List<@NotBlank @Size(max=80) String> interests,
        @NotNull @Size(max=10) List<@NotBlank String> preferred,
        @Min(15) @Max(720) int dailyMinutes,
        @NotNull @Size(max=1000) String goals,
        @NotNull LocalDate targetDate,
        @NotNull @Size(max=366) List<@NotNull LocalDate> exams,
        boolean paused
) {
    Map<String,Object> asMap() {
        return Map.ofEntries(
                Map.entry("fullName",fullName), Map.entry("degree",degree), Map.entry("branch",branch),
                Map.entry("year",year), Map.entry("skills",skills), Map.entry("interests",interests),
                Map.entry("preferred",preferred), Map.entry("dailyMinutes",dailyMinutes),
                Map.entry("goals",goals), Map.entry("targetDate",targetDate.toString()),
                Map.entry("exams",exams.stream().map(LocalDate::toString).toList()),
                Map.entry("paused", paused));
    }
}
