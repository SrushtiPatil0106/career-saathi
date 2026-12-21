package in.preptoplaced.placement;

import in.preptoplaced.ai.GuidanceAi;
import java.util.*;
import java.util.regex.Pattern;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** The model supplies a proposed problem and plan. Identity and stack stay server-owned. */
final class ProjectGenerator {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY).build();
    private static final String INSTRUCTION = """
        Propose a fresh student portfolio project for an Indian college, using the exact supplied stack
        and difficulty. Pick a different problem from the excluded titles. Use synthetic data.
        The answer string must itself contain a JSON object with exactly these five fields:
        title (5-70 characters), problem (20-220 characters), features (array of two short actions),
        milestones (array of three distinct actions including a test), storage (a database suggestion).
        Each action and storage suggestion must be 8-140 characters. Use plain text.
        No links, personal details, achievements, promises, percentages or external resources.
        """;
    private static final Pattern REJECT = Pattern.compile(
            "(?i)[\\p{Cc}\\p{Cf}<>@%]|://|www[.]|\\b[a-z0-9-]+[.](com|net|org|io|in|edu|dev)\\b|\\b(guarantee[ds]?|salary|lpa|vacancy|hiring)\\b");

    static Optional<ProjectBrief> generate(GuidanceAi ai, Comparison s, ProjectBrief template, List<String> titles) {
        var context = Map.of("role",s.career(),"stack",template.stack(),"difficulty",template.difficulty(),
                "skillLevels",s.levels(),"interests",ProjectBrief.approvedInterests(s),
                "dailyMinutes",s.minutes(),"excludedTitles",titles);
        var answer = ai.generate(INSTRUCTION,JSON.writeValueAsString(context));
        if (answer.isEmpty()) return Optional.empty();
        try {
            var root = JSON.readTree(answer.get());
            if (!root.isObject() || root.size() != 5) return Optional.empty();
            var title = text(root.path("title"),5,70);
            if (titles.stream().anyMatch(title::equalsIgnoreCase)) return Optional.empty();
            return Optional.of(new ProjectBrief("gemini-"+UUID.randomUUID(),title,template.career(),template.difficulty(),
                    text(root.path("problem"),20,220),actions(root.path("features"),2),template.stack(),
                    text(root.path("storage"),8,140),actions(root.path("milestones"),3),template.focus()));
        } catch (tools.jackson.core.JacksonException | IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    private static String text(JsonNode field, int min, int max) {
        if (!field.isString()) throw new IllegalArgumentException();
        String value = field.asString().strip();
        if (value.length()<min || value.length()>max || REJECT.matcher(value).find())
            throw new IllegalArgumentException();
        return value;
    }

    private static List<String> actions(JsonNode field, int count) {
        if (!field.isArray() || field.size()!=count) throw new IllegalArgumentException();
        var items = new ArrayList<String>();
        for (var action : field) {
            var value = text(action,8,140);
            if (items.stream().anyMatch(value::equalsIgnoreCase)) throw new IllegalArgumentException();
            items.add(value);
        }
        return List.copyOf(items);
    }
}
