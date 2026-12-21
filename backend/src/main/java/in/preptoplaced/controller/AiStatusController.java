package in.preptoplaced.controller;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.ai.Library;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Configuration only. This route never contacts a provider and never exposes a secret. */
@RestController
public class AiStatusController {
    private final GuidanceAi ai;
    private final Library library;

    public AiStatusController(GuidanceAi ai, Library library) {
        this.ai = ai;
        this.library = library;
    }

    public record Status(boolean geminiConfigured, boolean neuralSearch, boolean pgvector, int readings) {}

    @GetMapping("/api/v1/ai/status")
    public Status status() {
        return new Status(ai.available(),ai.available() && library.neuralEnabled(),
                library.pgEnabled(),library.sourceCount());
    }
}
