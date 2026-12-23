package in.preptoplaced.coach;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.ai.Library;
import in.preptoplaced.ai.MentorTools;
import in.preptoplaced.planner.PlanService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1/coach/chat")
public class MentorController {
    private final JdbcTemplate db;
    private final PrivateText vault;
    private final PlanService plans;
    private final GuidanceAi ai;
    private final Library library;

    MentorController(JdbcTemplate db, PrivateText vault, PlanService plans, GuidanceAi ai, Library library) {
        this.db = db;
        this.vault = vault;
        this.plans = plans;
        this.ai = ai;
        this.library = library;
    }

    public record ChatInput(@NotBlank @Size(max=1600) String question, boolean consent) {}
    public record Source(String title, String url) {}
    public record Exchange(UUID id, String question, String answer, List<Source> sources,
                           String source, Instant sentAt, boolean consent, String retrieval, String tool) {}

    @GetMapping
    List<Exchange> history(Principal principal) {
        UUID owner = UUID.fromString(principal.getName());
        return recent(owner, owner);
    }

    @GetMapping("/sessions/{id}")
    List<Exchange> conversation(Principal principal, @PathVariable UUID id) {
        UUID owner = UUID.fromString(principal.getName());
        requireSession(owner,id);
        return recent(owner,id);
    }

    private void requireSession(UUID owner, UUID session) {
        if (db.queryForList("SELECT id FROM coach_session WHERE owner_id=? AND id=?", UUID.class, owner, session).isEmpty())
            throw new ResponseStatusException(NOT_FOUND, "Conversation not found.");
    }

    private List<Exchange> recent(UUID owner, UUID session) {
        return db.query("""
                SELECT id,encrypted_exchange FROM coach_exchange WHERE owner_id=? AND session_id=?
                ORDER BY created_at DESC,id DESC LIMIT 50
                """, (rs,n) -> vault.open(owner+"/chat/"+rs.getString(1).toLowerCase(Locale.ROOT),
                rs.getString(2),Exchange.class),owner,session).reversed();
    }

    @PostMapping
    @ResponseStatus(CREATED)
    Exchange ask(Principal principal, @RequestBody @Valid ChatInput input) {
        UUID owner = UUID.fromString(principal.getName());
        return respond(owner,owner,input);
    }

    @PostMapping("/sessions/{id}")
    @ResponseStatus(CREATED)
    Exchange askIn(Principal principal, @PathVariable UUID id, @RequestBody @Valid ChatInput input) {
        UUID owner = UUID.fromString(principal.getName());
        requireSession(owner,id);
        return respond(owner,id,input);
    }

    private Exchange respond(UUID owner, UUID session, ChatInput input) {
        UUID id = UUID.randomUUID();
        StudentContext s = StudentContext.from(plans.context(owner));
        String question = input.question().strip();
        var recent = recent(owner,session);
        boolean followUp = !recent.isEmpty() && question.toLowerCase(Locale.ROOT).matches(
                "^(why|what else|tell me more|explain|how so|more|give me an example|what about that)[?.! ]*$");
        String topic = followUp ? recent.getLast().question() : question;
        // A follow-up cannot retroactively approve a private turn, even for query embedding.
        boolean approved = input.consent() && (!followUp || recent.getLast().consent());
        boolean external = approved && ai.available();
        var retrieval = library.retrieve(topic + " " + s.focus() + " " + s.career(), external);
        var docs = retrieval.documents();
        List<Source> sources = docs.stream().filter(d -> d.getOrDefault("url","").startsWith("https://"))
                .map(d -> new Source(d.get("title"),d.get("url"))).toList();

        Optional<GuidanceAi.Reply> answer = Optional.empty();
        if (external) {
            // Never include private turns that were sent without permission.
            String memory = recent.reversed().stream().filter(Exchange::consent).limit(2)
                    .map(m -> m.question() + " / " + m.answer()).collect(Collectors.joining("\n"));
            String references = docs.stream().map(d -> d.get("title") + " " + d.get("text"))
                    .collect(Collectors.joining("\n"));
            String evidence = "Role: " + s.career() + "\nReadings:\n" + references
                    + "\nEarlier approved turns, newest first:\n" + memory + "\nCurrent question: " + question;
            var tools = new MentorTools((int) s.profile().get("dailyMinutes"), (boolean) s.profile().get("paused"),
                    s.focusTask(), s.progress(), s.completed(), s.skills(),
                    (List<?>) s.path().get("learning"), (List<?>) s.path().get("missing"));
            answer = ai.mentor(evidence, tools);
        }
        String content = answer.isPresent() ? answer.get().answer() : local(s,topic,docs,followUp);
        var reply = new Exchange(id,question,content,sources,answer.isPresent() ? "GEMINI" : "RULE_BASED",
                Instant.now(),approved,retrieval.mode(),answer.map(GuidanceAi.Reply::tool).orElse(null));
        // An external request may finish after the student has deleted this conversation.
        int saved = db.update("""
                INSERT INTO coach_exchange(id,owner_id,session_id,encrypted_exchange,opted_in)
                SELECT ?,owner_id,id,?,? FROM coach_session WHERE owner_id=? AND id=?
                """,id,vault.seal(owner+"/chat/"+id,reply),approved,owner,session);
        if (saved == 0) throw new ResponseStatusException(NOT_FOUND,"Conversation not found.");
        return reply;
    }

    private String local(StudentContext s, String topic, List<Map<String,String>> docs, boolean followUp) {
        String q = topic.toLowerCase(Locale.ROOT);
        String focus = s.focus();
        String answer;
        if (q.matches("(?s).*(interview|placement|recruiter|hr round).*")) {
            answer = "For your " + s.career() + " interview, try this question first. "
                    + Practice.create("Technical",s.career(),"",focus,false).questions().getFirst().prompt()
                    + " Give yourself 90 seconds. Include one decision, a reason and a way to test it.";
        } else if (q.matches("(?s).*(project|portfolio|resume|résumé).*")) {
            answer = "Build a small feature using " + focus + " for your " + s.career()
                    + " portfolio. " + s.focusTask() + " Record a before-and-after example, one edge case and your own contribution. "
                    + "Keep résumé claims limited to what you can demonstrate.";
        } else if (q.matches("(?s).*(gap|skill|weak|missing|learn first).*")) {
            answer = "For " + s.career() + ", skills to strengthen are " + names(s.path().get("learning"))
                    + ". Missing skills are " + names(s.path().get("missing"))
                    + ". " + s.focusTask();
        } else if (q.matches("(?s).*(progress|completed|achieved|finished|done).*")) {
            answer = "Your " + s.career() + " roadmap is " + s.progress() + "% complete. "
                    + (s.completed().isEmpty() ? "No tasks are marked complete yet." :
                    "Completed work includes " + String.join(", ",s.completed().reversed().stream().limit(3).toList()) + ".")
                    + " " + s.focusTask();
        } else if (q.matches("(?s).*(next|today|roadmap|plan|time|study|schedule).*")) {
            answer = "You have set aside " + s.profile().get("dailyMinutes") + " minutes per day for " + s.career() + ". "
                    + s.focusTask() + " Finish by writing down one question you still have.";
        } else {
            answer = "I can offer a study suggestion for " + s.career() + ", but I can’t verify a specific answer to that question locally. "
                    + s.focusTask();
        }
        if (followUp) answer += " To go further, explain " + focus + " in three sentences and walk through a concrete example.";
        if (!docs.isEmpty() && !answer.contains(docs.getFirst().get("text")))
            answer += "\n\n" + docs.getFirst().get("title") + " — " + docs.getFirst().get("text");
        return answer;
    }

    private String names(Object value) {
        if (!(value instanceof List<?> list) || list.isEmpty()) return "none";
        return list.stream().map(Object::toString).collect(Collectors.joining(", "));
    }

    @DeleteMapping
    @ResponseStatus(NO_CONTENT)
    void clear(Principal principal) {
        db.update("DELETE FROM coach_exchange WHERE owner_id=? AND session_id=owner_id",UUID.fromString(principal.getName()));
    }
}
