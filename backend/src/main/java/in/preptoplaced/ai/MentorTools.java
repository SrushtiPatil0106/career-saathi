package in.preptoplaced.ai;

import java.util.List;
import java.util.Map;
import org.springframework.ai.tool.annotation.Tool;

/**
 * Request-local read-only views of an already authorised plan. No tool accepts
 * arguments, loads an account, executes SQL or changes the student's roadmap.
 */
public record MentorTools(int dailyMinutes, boolean paused, String nextAction, int progress,
                          List<String> completed, Map<String,Integer> skills,
                          List<?> learning, List<?> missing) {

    @Tool(description = "Read the daily study budget, pause state and next task for scheduling questions.")
    public Map<String,Object> studySchedule() {
        return Map.of("dailyMinutes",dailyMinutes, "paused",paused, "nextAction",nextAction);
    }

    @Tool(description = "Read completion percentage and up to three completed roadmap task titles.")
    public Map<String,Object> roadmapProgress() {
        return Map.of("completionPercent",progress, "completedTasks",completed.reversed().stream().limit(3).toList());
    }

    @Tool(description = "Read reported skill levels and the selected career's in-progress and missing skills.")
    public Map<String,Object> skillGaps() {
        return Map.of("skillLevels",skills, "inProgress",learning, "missing",missing);
    }

    @Tool(description = "Use the supplied public readings for general questions that need no private plan data.")
    public Map<String,Boolean> readingsOnly() {
        return Map.of("readingsOnly",true);
    }
}
