package in.preptoplaced.quiz;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/skill-checks")
public class QuizController {
    private final QuizService quizzes;

    QuizController(QuizService quizzes) {
        this.quizzes = quizzes;
    }

    public record Start(@NotBlank @Size(max = 60) String career, Boolean retryMissed) {
        public Start { retryMissed = Boolean.TRUE.equals(retryMissed); }
    }
    public record Submission(@NotNull @Size(min = 3, max = 3) List<@NotNull @Min(0) @Max(2) Integer> answers) {}

    @GetMapping
    public List<QuizService.Summary> history(Principal principal) {
        return quizzes.history(UUID.fromString(principal.getName()));
    }

    @GetMapping("/evidence")
    public QuizService.Evidence evidence(Principal principal, @RequestParam String career) {
        return quizzes.evidence(UUID.fromString(principal.getName()), career);
    }

    @GetMapping("/{id}")
    public QuizService.Result result(Principal principal, @PathVariable UUID id) {
        return quizzes.result(UUID.fromString(principal.getName()), id);
    }

    @PostMapping
    public QuizService.Attempt start(Principal principal, @Valid @RequestBody Start input) {
        return quizzes.start(UUID.fromString(principal.getName()), input.career(), input.retryMissed());
    }

    @PutMapping("/{id}/answers")
    public QuizService.Result submit(Principal principal, @PathVariable UUID id,
                                     @Valid @RequestBody Submission submission) {
        return quizzes.submit(UUID.fromString(principal.getName()), id, submission.answers());
    }
}
