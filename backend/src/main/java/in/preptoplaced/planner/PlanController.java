package in.preptoplaced.planner;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PlanController {
    private final PlanService plans;

    public PlanController(PlanService plans) {
        this.plans = plans;
    }

    public record Selection(@NotBlank String career) {}
    public record Completion(@NotNull Boolean completed) {}
    public record Activity(@Min(1) @Max(1440) int minutes) {}

    @GetMapping("/plan")
    public Map<String,Object> plan(Principal student) {
        return plans.snapshot(UUID.fromString(student.getName()));
    }

    @PutMapping("/profile")
    public Map<String,Object> profile(Principal student, @Valid @RequestBody Profile profile) {
        return plans.save(UUID.fromString(student.getName()), profile);
    }

    @PutMapping("/career")
    public Map<String,Object> choose(Principal student, @Valid @RequestBody Selection body) {
        return plans.select(UUID.fromString(student.getName()), body.career());
    }

    @PutMapping("/tasks/{id}")
    public Map<String,Object> complete(Principal student, @PathVariable UUID id,
                                       @Valid @RequestBody Completion body) {
        return plans.complete(UUID.fromString(student.getName()), id, body.completed());
    }

    @PostMapping("/activity")
    public Map<String,Object> activity(Principal student, @Valid @RequestBody Activity body) {
        return plans.activity(UUID.fromString(student.getName()), body.minutes());
    }
}
