package in.preptoplaced.controller;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.planner.PlanService;
import java.util.*;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/v1")
public class ExplanationController {
    private final GuidanceAi ai;
    private final PlanService plans;
    private final ObjectMapper json;
    public ExplanationController(GuidanceAi ai, PlanService plans, ObjectMapper json) {
        this.ai=ai; this.plans=plans; this.json=json;
    }
    @PostMapping("/explain")
    @SuppressWarnings("unchecked")
    public Map<String,String> explain(Principal user) {
        var plan = plans.snapshot(UUID.fromString(user.getName()));
        var roles = ((List<Map<String,Object>>)plan.get("careers")).stream().limit(3).toList();
        var aiText = ai.generate("Explain the three ranked career paths in the supplied order. Suggest one practical exercise that distinguishes their skills. No numbers, rankings, probabilities or new career names. Use under 130 words.",
                json.writeValueAsString(roles)).filter(t -> !t.matches("(?s).*[0-9%].*"));
        if (aiText.isPresent()) return Map.of("source","Gemini","answer",aiText.get());
        var result = new StringJoiner("\n\n");
        for (var r:roles) {
            List<String> pending=new ArrayList<>((List<String>)r.get("learning"));
            pending.addAll((List<String>)r.get("missing"));
            result.add(r.get("name")+" — "+r.get("reason")+" "+(pending.isEmpty() ?
                "Try a portfolio project that combines the skills you know." : "Start with "+pending.getFirst()+" and practise it in a small project."));
        }
        return Map.of("source","Rule-based guidance","answer",result.toString());
    }
}
