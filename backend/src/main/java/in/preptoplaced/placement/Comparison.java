package in.preptoplaced.placement;

import java.util.*;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** A deliberately small, non-identifying view of the authenticated student's plan. */
record Comparison(String career, List<String> required, List<String> catalogue, Map<String,Number> levels,
                  List<String> interests, int minutes) {
    @SuppressWarnings("unchecked")
    static Comparison from(Map<String,Object> plan) {
        var profile = (Map<String,Object>) plan.get("profile");
        var role = (Map<String,Object>) plan.get("selectedCareer");
        if (profile == null || role == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Complete your profile and choose a career first.");
        }
        var skills = (Map<String,Number>) profile.get("skills");
        var required = (Map<String,Number>) role.get("required");
        var catalogue = new LinkedHashSet<>((List<String>) plan.get("skills"));
        catalogue.addAll(required.keySet());
        catalogue.addAll(skills.keySet());
        catalogue.addAll(List.of("Node.js", "MongoDB", "MySQL", "PostgreSQL", "Spring", "C++", "C#", "Angular",
                "Vue.js", "Next.js", "Azure", "GCP", "Terraform", "Tableau", "TensorFlow", "PyTorch", "Pandas",
                "NumPy", "Django", "Flask", "Go", "Figma", "PowerPoint", "Jenkins", "Redis", "Kafka", "JPA", "JUnit"));
        return new Comparison(role.get("name").toString(), new ArrayList<>(required.keySet()),
                new ArrayList<>(catalogue), skills, (List<String>) profile.get("interests"),
                ((Number) profile.get("dailyMinutes")).intValue());
    }

    private static final Map<String,String> ALIASES = Map.ofEntries(
        Map.entry("JavaScript", "JavaScript|(?<![.])JS"), Map.entry("TypeScript", "TypeScript|TS"),
        Map.entry("Spring", "spring(?![ -]?(?:Boot|AI))"),
        Map.entry("Node.js", "node[ .]?js"), Map.entry("React", "react(?:[ .]?js)?"),
        Map.entry("REST APIs", "REST(?:ful)?(?:[ -]?APIs?)?"), Map.entry("Git", "git(?:hub|lab)?"),
        Map.entry("Machine Learning", "machine[ -]learning|ML"), Map.entry("Deep Learning", "deep[ -]learning"),
        Map.entry("Spring Boot", "spring[ -]?boot"), Map.entry("Generative AI", "generative AI|GenAI"),
        Map.entry("AWS", "AWS|Amazon Web Services"), Map.entry("Kubernetes", "Kubernetes|k8s"),
        Map.entry("PostgreSQL", "postgres(?:ql)?"), Map.entry("CI/CD", "CI[ /-]CD"),
        Map.entry("Data Visualisation", "data visuali[sz]ation"), Map.entry("Power BI", "power ?bi"), Map.entry("Go", "Golang|(?-i:Go)(?= programming| developer|,| /)"));

    // Only names from the curated catalogue can become keys here.
    private static final Map<String,Pattern> SKILLS = new java.util.concurrent.ConcurrentHashMap<>();

    List<String> detect(String text) {
        return catalogue.stream().filter(skill -> {
            String expression = ALIASES.getOrDefault(skill, Pattern.quote(skill));
            // Match Java separately from JavaScript and SQL separately from NoSQL.
            var pattern = SKILLS.computeIfAbsent(skill, key ->
                    Pattern.compile("(?i)(?<![a-z0-9])(?:" + expression + ")(?![a-z0-9+#])"));
            return pattern.matcher(text).find();
        }).toList();
    }

    record Revision(String before, String after, String explanation) {}
    record ResumeReport(List<String> found, List<String> gaps, List<String> suggestions, List<Revision> revisions) {}

    ResumeReport resume(String text) {
        var found = detect(text);
        var gaps = required.stream().filter(skill -> !found.contains(skill)).toList();
        var advice = new ArrayList<String>();
        if (!text.contains("@")) advice.add("Check that a recruiter can find a professional email address.");
        if (!matches(text, "education|academic|degree")) advice.add("Add an Education heading with degree, college and expected graduation.");
        if (!matches(text, "skills|technologies|tech stack")) advice.add("Group your technical skills under a clear Skills heading.");
        if (!matches(text, "project|portfolio")) advice.add("Describe one course or personal project. State the problem, your contribution and the result you can demonstrate.");
        if (!matches(text, "internship|experience|volunteer")) advice.add("If you have internship or volunteer experience, give it a heading. Otherwise lead with coursework and projects.");
        if (!matches(text, "github|portfolio|gitlab")) advice.add("If you have a public project, link its repository and include a README with setup steps.");

        var edits = new ArrayList<Revision>();
        for (var line : text.split("\\R")) {
            var original = line.strip().replaceFirst("^[•*–-]\\s*", "");
            if (original.length() < 12 || original.length() > 280 || original.contains("@")) continue;
            // Keep collaborative wording and avoid turning a duty into a claim of success.
            var concise = original.replaceFirst("(?i)^I (built|created|implemented|developed|designed|tested|fixed|wrote|deployed|maintained|contributed|documented|analysed|analyzed) ", "$1 ")
                    .replaceFirst("(?i)^(?:I )?worked on (?:the )?development of ", "Contributed to developing ")
                    .replaceFirst("(?i)^(?:I )?worked on ", "Contributed to ")
                    .replaceFirst("(?i)^(?:I )?was responsible for ", "Responsible for ")
                    .replaceFirst("(?i)^(?:I )?was involved in ", "Participated in ")
                    .replaceFirst("(?i)^(?:I )?made use of ", "Used ")
                    .replaceAll("(?i) in order to ", " to ")
                    .replaceAll("(?i) with the help of ", " with ");
            var improved = concise
                    .replaceAll("(?i)\\bresponsible of\\b", "responsible for")
                    .replaceAll("(?i)\\bdevelopped\\b", "developed")
                    .replaceAll("(?i)\\bproficent\\b", "proficient")
                    .replaceAll("(?i)\\bexperiance\\b", "experience")
                    .replaceAll("(?i)\\busing using\\b", "using")
                    .replaceAll("(?i)\\bthe the\\b", "the");
            if (!original.equals(improved)) {
                improved = Character.toUpperCase(improved.charAt(0)) + improved.substring(1);
                String why = original.equals(concise)
                        ? "Check this spelling or repeated word against your original meaning."
                        : "Use fewer words to describe the same work. Keep team contributions distinct from individual ownership.";
                if (!detect(original).isEmpty())
                    why += " Be ready to show how you used " + detect(original).getFirst() + " in this example.";
                edits.add(new Revision(original, improved, why));
            }
            if (edits.size() >= 4) break;
        }
        if (matches(text, "worked on|helped with|various tasks|team player|hardworking")) {
            advice.add("Replace broad phrases like “worked on” with your specific action, the tool you used and an outcome you can verify.");
        }
        if (advice.isEmpty()) advice.add("Check each bullet against your repository or report. Keep only claims you can defend in an interview.");
        return new ResumeReport(found, gaps, advice, edits);
    }

    record JobReport(List<String> mandatory, List<String> preferred, List<String> mentioned,
                     List<String> qualifications, List<String> experience, List<String> responsibilities,
                     List<String> found, List<String> gaps, List<String> preparation) {}

    JobReport job(String description) {
        var mandatory = new LinkedHashSet<String>();
        var preferred = new LinkedHashSet<String>();
        var all = new LinkedHashSet<>(detect(description));
        var qualifications = new LinkedHashSet<String>();
        var experience = new LinkedHashSet<String>();
        var duties = new LinkedHashSet<String>();
        description = description.replaceAll("(?i)\\s+(?=(?:preferred|mandatory|required|responsibilities|qualifications|experience)(?: skills)?:)", "\n");
        String section = "";
        for (String piece : description.split("(?:[\\n;•]|(?<=[.!?])\\s+|(?i:,(?=\\s*(?:preferred|bonus|required|mandatory|nice to have)\\b)))")) {
            String line = piece.strip();
            if (line.isBlank()) continue;
            var label = line.split(":", 2)[0].strip();
            boolean pref = matches(line, "preferred|bonus|nice[ -]to[ -]have|desirable|optional|a plus|good to have");
            boolean must = matches(line, "requires?|required|requirements?|mandatory|must|essential|minimum");
            boolean qual = matches(line, "qualifications?|bachelor|master|degree|b\\.? ?tech|m\\.? ?tech|b\\.e\\.|bca|mca|b\\.?sc|graduate|diploma|cgpa");
            boolean exp = matches(line, "experience|fresher|years?|yrs|months?");
            boolean duty = matches(line, "responsibilities|duties|you will|your role|build|maintain|implement|design|develop|analyse|analyze|collaborate|manage|monitor|create");
            if (label.length() <= 48 && (line.contains(":") || (label.split("\\s+").length <= 3 && detect(label).isEmpty()))) {
                if (pref) section = "preferred";
                else if (must) section = "required";
                else if (qual) section = "qualifications";
                else if (exp) section = "experience";
                else if (duty) section = "responsibilities";
                else if (line.contains(":")) section = "";
            }
            if (pref || (!must && section.equals("preferred"))) preferred.addAll(detect(line));
            else if (must || section.equals("required")) mandatory.addAll(detect(line));
            String detail = line.replaceFirst("^[^:]{1,48}:\\s*", "").strip();
            if (detail.isBlank() || matches(detail, "^(qualifications?|responsibilities|experience|duties)$")) continue;
            if (qual || (section.equals("qualifications") && !exp && !duty && !pref)) qualifications.add(detail);
            if (exp || (section.equals("experience") && !qual && !duty && !pref)) experience.add(detail);
            if (duty || (section.equals("responsibilities") && !qual && !exp && !pref)) duties.add(detail);
        }
        preferred.removeAll(mandatory);
        var mentioned = all.stream().filter(s -> !mandatory.contains(s) && !preferred.contains(s)).toList();
        var ordered = new LinkedHashSet<>(mandatory);
        ordered.addAll(preferred);
        ordered.addAll(mentioned);
        var found = ordered.stream().filter(levels::containsKey).toList();
        var gaps = ordered.stream().filter(s -> !levels.containsKey(s)).toList();
        var steps = new ArrayList<String>();
        for (var skill : gaps) {
            String priority = mandatory.contains(skill) ? "Required" : preferred.contains(skill) ? "Preferred" : "Confirm relevance";
            steps.add(priority + " · " + skill + " — " + practice(skill));
        }
        if (!found.isEmpty()) steps.add("Prepare one project example using " + String.join(" or ", found.stream().limit(3).toList()) + ". Explain your contribution and one trade-off.");
        if (all.isEmpty()) steps.add("No catalogue terms were recognised. Highlight the tools in the posting and verify each requirement manually.");
        return new JobReport(List.copyOf(mandatory), List.copyOf(preferred), mentioned, List.copyOf(qualifications),
                List.copyOf(experience), List.copyOf(duties), found, gaps, steps);
    }

    private static String practice(String skill) {
        return switch (skill) {
            case "SQL", "MySQL", "PostgreSQL" -> "Join two tables and explain how an index changes the query plan.";
            case "React", "JavaScript", "TypeScript" -> "Build a searchable list and test the loading, empty and error states.";
            case "Java", "Spring Boot", "REST APIs", "Spring" -> "Implement a validated registration endpoint and test duplicate entries.";
            case "Python", "Pandas", "Excel" -> "Clean a dataset with missing values and check the totals independently.";
            case "Git" -> "Make a branch, open a pull request and resolve a conflict.";
            case "Docker", "Kubernetes", "AWS" -> "Package a small service and document health checks and rollback.";
            default -> "Complete one beginner exercise, apply it to a small task from the role and explain your choices.";
        };
    }

    private static boolean matches(String text, String regex) {
        return Pattern.compile("(?i)\\b(?:" + regex + ")\\b").matcher(text).find();
    }
}
