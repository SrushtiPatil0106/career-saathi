package in.preptoplaced.placement;

import java.util.Map;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Best-effort redaction for human review. The student still has to check for identifiers. */
final class ResumePrivacy {
    private static final int LIMIT = 6000;
    private static final Pattern EMAIL = Pattern.compile("\\S{1,254}@\\S+");
    private static final Pattern LINK = Pattern.compile("(?i)(?:https?://|www\\.|(?:linkedin|github|gitlab)\\.com/)\\S+");
    private static final Pattern PHONE = Pattern.compile("\\+?(?:\\p{Nd}[\\h().-]{0,3}){8,18}\\p{Nd}");
    private static final Pattern HIDDEN = Pattern.compile("[\\p{Cf}\\p{Cc}&&[^\\n\\t]]");

    public record Preview(String career, String excerpt, boolean truncated) {}
    public record Approval(String career, String excerpt) {}

    private static String mask(String text, Map<String,Object> plan) {
        String clean = HIDDEN.matcher(text.replace("\r\n","\n").replace('\r','\n')).replaceAll("");
        clean = EMAIL.matcher(clean).replaceAll("[email]");
        clean = LINK.matcher(clean).replaceAll("[link]");
        clean = PHONE.matcher(clean).replaceAll("[number]");
        if (plan.get("profile") instanceof Map<?,?> profile && profile.get("fullName") instanceof String name
                && !name.isBlank()) {
            String match = "(?iu)(?<![\\p{L}\\p{N}\\[])" + Pattern.quote(name.strip()) + "(?![\\p{L}\\p{N}\\]])";
            clean = clean.replaceAll(match, "[name]");
        }
        return clean;
    }

    // Return only candidate lines verbatim. The student must choose and review one
    // before an interview is created. Nothing here is stored or sent to a model.
    private static final Pattern ACTION = Pattern.compile(
            "(?i)^(?:I )?(?:built|created|designed|deployed|developed|implemented|tested|analysed|analyzed|"
            + "maintained|worked on|contributed to|automated|wrote|led|managed|documented|fixed)\\b");

    static List<String> practiceLines(String text, Map<String,Object> plan) {
        return text.lines().map(String::strip)
                .map(line -> line.replaceFirst("^[•*–-]\\s*", ""))
                .filter(line -> line.length() >= 15 && line.length() <= 400)
                .filter(line -> ACTION.matcher(line).find() && !line.contains("@") && mask(line,plan).equals(line))
                .distinct().limit(4).toList();
    }

    static Preview preview(String text, String career, Map<String,Object> plan) {
        String clean = mask(text,plan);
        int end = Math.min(clean.length(),LIMIT);
        if (end > 0 && Character.isHighSurrogate(clean.charAt(end-1))) end--;
        return new Preview(career,clean.substring(0,end),end < clean.length());
    }

    static String approved(Approval approval, String career, Map<String,Object> plan) {
        if (approval == null || !career.equals(approval.career()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Preview the text for your current career before granting permission.");
        var excerpt = approval.excerpt();
        if (excerpt == null || excerpt.isBlank() || excerpt.length() > LIMIT)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Review a non-empty excerpt of at most 6,000 characters.");
        // Avoid silently changing what the student has approved.
        if (excerpt.contains("@") || !mask(excerpt,plan).equals(excerpt))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Remove names, contact details, links or hidden characters from the excerpt and approve it again.");
        return excerpt;
    }
}
