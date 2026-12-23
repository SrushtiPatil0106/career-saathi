package in.preptoplaced.coach;

import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.CONFLICT;

record StudentContext(String career, Map<String,Object> profile, Map<String,Object> path,
                      Map<String,Object> next, List<String> completed, int progress) {

    @SuppressWarnings("unchecked")
    static StudentContext from(Map<String,Object> data) {
        if (data.get("selectedCareer") == null || data.get("profile") == null)
            throw new ResponseStatusException(CONFLICT, "Select a career path first.");
        return new StudentContext((String) data.get("selected"), (Map<String,Object>) data.get("profile"),
                (Map<String,Object>) data.get("selectedCareer"), (Map<String,Object>) data.get("nextTask"),
                (List<String>) data.getOrDefault("completedTasks", List.of()), (int) data.get("progress"));
    }

    @SuppressWarnings("unchecked")
    Map<String, Integer> skills() { return (Map<String,Integer>) profile.get("skills"); }

    String focus() {
        if (next != null && next.get("skill") != null) return next.get("skill").toString();
        for (String field : List.of("learning","missing","learned")) {
            if (path.get(field) instanceof List<?> list && !list.isEmpty()) return list.getFirst().toString();
        }
        return "validation";
    }

    String focusTask() {
        if (Boolean.TRUE.equals(profile.get("paused")))
            return "Your plan is paused. Resume it in Profile when you are ready.";
        if (next != null)
            return "Your next task is “" + next.get("title") + "” (" + next.get("minutes") + " min today, "
                    + next.getOrDefault("remainingMinutes",next.get("minutes")) + " min left in total). " + next.get("instructions");
        if (progress == 100) return "Your plan is complete. Test your knowledge with a technical interview.";
        return "Check the roadmap for the next available task. Use any spare time to review your last exercise.";
    }
}
