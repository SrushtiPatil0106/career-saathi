package in.preptoplaced.placement;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Practice budgets measure one exercise, never time to proficiency or chances of selection. */
public record JobPlan(UUID id, String career, OffsetDateTime createdAt, int dailyMinutes,
                      int remainingMinutes, int studyDays, List<Task> tasks) {
    public record Task(int position, String skill, String priority, String exercise, String resourceUrl,
                       int minutes, boolean completed, Integer firstDay, Integer lastDay) {}

    record Item(int position, String skill, String priority, String exercise, String url, boolean done) {}

    static JobPlan schedule(UUID id, String career, OffsetDateTime createdAt, int dailyMinutes, List<Item> items) {
        var tasks = new ArrayList<Task>();
        int remaining = 0;
        for (var item : items) {
            int minutes = switch (item.priority()) {
                case "Required" -> 45;
                case "Preferred" -> 30;
                case "Confirm relevance" -> 15;
                default -> throw new IllegalStateException("Unknown job preparation priority.");
            };
            String exercise = item.exercise() == null ? Comparison.practice(item.skill())
                    : item.exercise() + ". Check your result against a second example.";
            if (item.priority().equals("Confirm relevance")) {
                exercise = "Check what the posting expects for " + item.skill()
                        + ". Find one example of its use in the role and note a question to ask the recruiter.";
            }
            // Day numbers describe a sequence of study sessions, separate from the dated roadmap.
            Integer firstDay = item.done() ? null : remaining / dailyMinutes + 1;
            if (!item.done()) remaining += minutes;
            Integer lastDay = item.done() ? null : Math.ceilDiv(remaining, dailyMinutes);
            tasks.add(new Task(item.position(), item.skill(), item.priority(), exercise, item.url(),
                    minutes, item.done(), firstDay, lastDay));
        }
        return new JobPlan(id, career, createdAt, dailyMinutes, remaining,
                Math.ceilDiv(remaining, dailyMinutes), List.copyOf(tasks));
    }
}
