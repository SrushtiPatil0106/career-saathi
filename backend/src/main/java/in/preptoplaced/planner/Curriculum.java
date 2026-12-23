package in.preptoplaced.planner;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.*;
import static java.util.Map.entry;

/** Read a small, curated catalogue. SQL position is the prerequisite order within each path. */
final class Curriculum {
    record Skill(String name, String url, String exercise) {}
    record Path(String name, String description, List<String> interests,
                Map<String,Integer> required, List<String> additional) {}
    record Match(Path path, int points, Map<String,Object> details) {}

    final Map<String, Skill> skills = new LinkedHashMap<>();
    final Map<String, Path> paths = new LinkedHashMap<>();

    Curriculum(JdbcTemplate db) {
        db.query("select name,resource_url,exercise from skill order by name", rs -> {
            String name = rs.getString(1);
            skills.put(name,new Skill(name,rs.getString(2),rs.getString(3)));
        });
        db.query("select name,description from career_path order by name", rs -> {
            String name = rs.getString(1);
            paths.put(name,new Path(name,rs.getString(2),new ArrayList<>(),new LinkedHashMap<>(),new ArrayList<>()));
        });
        db.query("select career,interest from career_interest order by interest", rs -> {
            paths.get(rs.getString(1)).interests.add(rs.getString(2));
        });
        db.query("select career,skill,required_level from career_skill order by position_no", rs -> {
            Path path = paths.get(rs.getString(1));
            String skill = rs.getString(2);
            int level = rs.getInt(3);
            if (rs.wasNull()) path.additional.add(skill);
            else path.required.put(skill,level);
        });
    }

    List<Match> ranked(Profile student) {
        return paths.values().stream().map(p -> match(p,student))
                .sorted(Comparator.comparingInt(Match::points).reversed()
                        .thenComparing(m -> m.path.name)).toList();
    }

    private Match match(Path path, Profile student) {
        List<String> learned = new ArrayList<>(), learning = new ArrayList<>(), missing = new ArrayList<>();
        Map<String,Integer> levels = student == null ? Map.of() : student.skills();
        int minutes = 0;
        for (var target : path.required.entrySet()) {
            String skill = target.getKey();
            int level = levels.getOrDefault(skill,0);
            if (level >= target.getValue()) learned.add(skill);
            else {
                (level > 0 ? learning : missing).add(skill);
                minutes += (target.getValue() - level) * 60;
            }
        }
        boolean preferred = student != null && student.preferred().contains(path.name);
        List<String> interests = student == null ? List.of() : path.interests.stream()
                .filter(i -> student.interests().stream().anyMatch(i::equalsIgnoreCase)).toList();
        int coverage = Math.round(100f * learned.size() / path.required.size());
        // Ranking points order the catalogue. The displayed coverage uses only met requirements.
        int points = coverage + (preferred ? 50 : 0) + interests.size() * 20;
        String reason = (preferred ? "A preferred path. " : "")
                + (interests.isEmpty() ? "" : "Shares your interests in " + String.join(", ",interests) + ". ")
                + learned.size() + " of " + path.required.size() + " requirements met. "
                + path.required.keySet().stream().filter(s -> !learned.contains(s)).findFirst()
                    .map(s -> "Prioritise " + s + ".").orElse("Apply your skills in a portfolio project.");
        String focus = path.required.keySet().stream().filter(s -> !learned.contains(s))
                .findFirst().orElseGet(() -> path.required.keySet().iterator().next());
        int studyDays = student == null ? 0 : Math.ceilDiv(minutes,student.dailyMinutes());
        return new Match(path,points,Map.ofEntries(
                entry("studyDays", studyDays),
                entry("exercise", skills.get(focus).exercise()),
                entry("practiceTip", practiceTip(student)),
                entry("name",path.name),entry("description",path.description),entry("interests",path.interests),
                entry("required",path.required),entry("additional",path.additional),entry("learned",learned),
                entry("learning",learning),entry("missing",missing),entry("coverage",coverage),
                entry("minutes",minutes),entry("reason",reason)));
    }

    // Use the student's stage and intent for advice only. Neither the academic
    // programme nor free-form goals should become a proxy for skill coverage.
    private String practiceTip(Profile student) {
        if (student == null) return "";
        String goals = student.goals().toLowerCase(Locale.ROOT);
        if (goals.matches("(?s).*\\b(internship|internships|intern)\\b.*"))
            return "For internship applications, document what you tried and a test a reviewer can repeat.";
        if (goals.matches("(?s).*\\b(placements?|interviews?|campus)\\b.*"))
            return "For a campus interview, prepare a 90-second explanation of one design decision.";
        if (goals.matches("(?s).*\\b(portfolio|projects?)\\b.*"))
            return "For your portfolio, add a setup guide, sample input and expected output.";
        return student.year() <= 2
                ? "Start with one example from a course, then ask a classmate to test it."
                : "Connect this exercise to a course project and document a trade-off you can defend.";
    }
}
