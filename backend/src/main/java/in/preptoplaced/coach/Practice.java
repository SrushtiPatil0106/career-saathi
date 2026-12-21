package in.preptoplaced.coach;

import java.util.*;
import java.util.regex.Pattern;

import static java.util.Locale.ROOT;

/** A practice score counts observable signals. It makes no judgement of technical correctness. */
final class Practice {
    static final String PROPOSAL = "Proposed project:";
    record Criterion(String name, String words) {
        boolean present(String answer) {
            return Arrays.stream(words.split("[|]")).anyMatch(w ->
                    Pattern.compile("(?<![a-z0-9])" + Pattern.quote(w) + "(?![a-z0-9])")
                            .matcher(answer.toLowerCase(ROOT)).find());
        }
    }
    record Question(String topic, String prompt, String example, List<Criterion> criteria) {
        Question withPrompt(String replacement) { return new Question(topic,replacement,example,criteria); }
        Grade grade(String text) {
            List<String> met = new ArrayList<>(), missing = new ArrayList<>();
            for (Criterion c : criteria) (c.present(text) ? met : missing).add(c.name);
            return new Grade(met, missing);
        }
    }
    record Grade(List<String> met, List<String> missing) {}
    record SetOfQuestions(List<Question> questions, String questionSource) {
        // Version 0.3 stored only the questions. All those prompts came from this bank.
        SetOfQuestions {
            if (questionSource == null) questionSource = "RULE_BASED";
        }
    }
    private static final Criterion REASON = new Criterion("Reasoning", "because|so that|therefore|as a result|since|to avoid|so|otherwise|instead of");
    private static final Criterion VERIFY = new Criterion("Verification", "verify|verified|test|tests|testing|tested|check|checked|measure|measured|review|reviewed|compared|compare|validated|validate");
    private static final Criterion ACTION = new Criterion("Personal action", "i built|i made|i helped|i wrote|i used|i chose|i led|i changed|i asked|i created|i worked|i learned|i designed|i implemented|my role|my task|i fixed|i tested|i found|i suggested|i took");
    private static final Criterion EVIDENCE = new Criterion("Outcome or evidence", "result|outcome|improved|reduced|increased|feedback|learned|demo|delivered|reported|impact|resulted|completed|evidence|commit|portfolio|succeeded");
    private static final Criterion SITUATION = new Criterion("Context", "during|when|while|project|deadline|team|college|course|college|semester|class|assignment|internship|club|group|challenge|problem|goal");
    private static final Criterion DESIGN = new Criterion("Design decision", "chose|choose|design|approach|trade-off|alternative|instead|option|decided|used|use|prefer|considered");
    private static final Criterion FAILURE = new Criterion("Failure mode", "fail|failed|failure|error|incorrect|missing|timeout|broken|invalid|risk|slow|bug|issue|wrong|exception|duplicate|duplicates|offline");
    private static final Criterion FIX = new Criterion("Remedy", "fix|fixed|change|changed|prevent|retry|correct|replace|replaced|handle|solve|solved|avoid|adjust|reject|rollback|recover|add|added|fallback");

    private static Question ask(String topic, String prompt, String example, Criterion a, Criterion b, Criterion c) {
        return new Question(topic, prompt, example, List.of(a, b, c, REASON));
    }

    static SetOfQuestions create(String mode, String career, String detail, String skill, boolean advanced) {
        return create(mode,career,detail,skill,advanced,0);
    }

    static SetOfQuestions create(String mode, String career, String detail, String skill,
                                 boolean advanced, long previous) {
        int variant = (int)(previous % 3);
        String subject = "“" + detail + "”";
        if ("Project".equals(mode) && detail.startsWith(PROPOSAL))
            return proposal(subject,variant,advanced);
        List<Question> prompts = switch (mode) {
            case "HR" -> List.of(
                    ask("Motivation", pick(variant,
                            "What experience made you want to pursue the " + career + " role?",
                            "Which college assignment helped you discover that you enjoy the work of a " + career + "?",
                            "How did trying a new skill such as " + skill + " influence the career you want to pursue?"),
                            "During [real course or project], I worked on [task]. I chose this role because [reason]. I learned [specific lesson] and now want to apply it to [problem].",
                            SITUATION, ACTION, EVIDENCE),
                    ask("Teamwork", pick(variant,
                            "Describe a disagreement on a team and your part in resolving it.",
                            "Describe a team deadline at risk. How did you help everyone agree on a smaller goal?",
                            "How did you help a teammate learn something difficult without taking over their work?"),
                            "When our team faced [situation], I suggested [action] because [constraint]. The outcome was [observable result].",
                            SITUATION, ACTION, EVIDENCE),
                    ask("Reflection", pick(variant,
                            "Tell me about a mistake and the check you now use to avoid repeating it.",
                            "How did you check that acting on critical feedback actually improved your work?",
                            "When was your first solution inadequate, and how did you check your revised approach?"),
                            "I found [issue]. I changed [process] because [cause]. I tested the change by [method] and learned [lesson].",
                            ACTION, VERIFY, EVIDENCE));
            case "Résumé" -> List.of(
                    ask("Ownership", pick(variant,
                            "Your résumé says " + subject + ". What did you personally contribute?",
                            "Your résumé mentions " + subject + ". Which part could you reproduce independently and why?",
                            "Consider " + subject + ". Where did your responsibilities begin and end?"),
                            "During [context], my role was [responsibility]. I built [specific part] because [need]. The evidence is [real artifact].",
                            SITUATION, ACTION, EVIDENCE),
                    ask("Evidence", pick(variant,
                            "How would you demonstrate that contribution to an interviewer?",
                            "Which artifact would help you verify your résumé claim in a short demonstration?",
                            "How would you separate the result of your work from other contributions using evidence?"),
                            "I used [tool] to compare [before and after] because [reason]. I would show [real demo or result].",
                            ACTION, VERIFY, EVIDENCE),
                    ask("Transfer", pick(variant,
                            "Which lesson from that experience would you apply as a " + career + "?",
                            "Which decision would you make differently if you repeated that work as a " + career + "?",
                            "How could you adapt your approach to the constraints of a different " + career + " project?"),
                            "When [constraint] arose, I chose [approach] because [reason]. I learned [lesson] and would apply it to [specific task].",
                            SITUATION, DESIGN, EVIDENCE));
            case "Project" -> List.of(
                    ask("Design", pick(variant,
                            "For " + subject + ", what problem did you solve and which design decision did you own?",
                            "For " + subject + ", which feature did you prioritise over another and why?",
                            "For " + subject + ", how did resource or time limits shape a choice you made?"),
                            "The goal was [need]. I chose [approach] instead of [alternative] because [constraint]. My role was [personal work].",
                            SITUATION, DESIGN, ACTION),
                    ask("Debugging", pick(variant,
                            "Describe one failure in that project. How did you isolate and fix it?",
                            "If a user reported an intermittent error, how would you reproduce and fix it?",
                            "If a change broke a working feature, how would you identify the regression and verify a repair?"),
                            "A test showed [failure]. I changed [specific part] because [cause]. I verified the fix with [reproduction steps].",
                            FAILURE, FIX, VERIFY),
                    ask("Evidence", pick(variant,
                            "What would you show to a placement panel to demonstrate the impact of the project?",
                            "Which test or demonstration best shows that your feature solves the original problem?",
                            "How would you show a reviewer the difference between your first version and the current one?"),
                            "I built [component]. I would show a demo and compare [before and after] because [goal]. Include only observations you can support.",
                            ACTION, VERIFY, EVIDENCE));
            default -> {
                Topic t = TechnicalTopics.select(career, variant, TOPICS.getOrDefault(career, DEFAULT));
                String extra = advanced ? " Include an alternative and a trade-off." : " Explain your reasoning to a classmate.";
                yield List.of(
                        ask(t.label, t.question + extra, t.answer,
                                new Criterion(t.first, t.keywords1), new Criterion(t.second, t.keywords2), DESIGN),
                        ask("Debugging", "Consider " + t.failure + ". How would you find the cause, fix it and verify the result?",
                                "I would reproduce the failure with the smallest input and check the output at each step. I would change only the failing step because this isolates the cause, then add a regression test.",
                                FAILURE, FIX, VERIFY),
                        ask("Testing", pick(variant,
                                "How would you test a small " + skill + " exercise, including a case that should fail?",
                                "Which boundary case in a " + skill + " exercise could reveal a bug, and what outcome should a test assert?",
                                "How would you turn an unexpected failure in a " + skill + " exercise into a repeatable regression test?"),
                                "I would test a normal example and an invalid input. I would compare each actual result with the expected output because a clean run alone can hide errors.",
                                VERIFY, FAILURE, new Criterion("Expected behaviour", "expected|expect|returns|return|output|assert|result|response|should")));
            }
        };
        if (!"Technical".equals(mode)) {
            var first = prompts.getFirst();
            var challenge = advanced ? " Explain a trade-off and how you assessed the outcome."
                    : " Start with one concrete example from your own work.";
            prompts = List.of(first.withPrompt(first.prompt() + challenge), prompts.get(1), prompts.get(2));
        }
        return new SetOfQuestions(prompts,"RULE_BASED");
    }

    private static String pick(int variant, String first, String second, String third) {
        return switch (variant) { case 1 -> second; case 2 -> third; default -> first; };
    }

    private static SetOfQuestions proposal(String subject, int variant, boolean advanced) {
        var plan = new Criterion("Planned work", "would|could|plan|propose|will|intend");
        String extra = advanced ? " Compare two approaches and their trade-offs." : " Give a concrete first step.";
        return new SetOfQuestions(List.of(
                ask("Design", subject + " " + pick(variant,
                        "How would you design a first version to solve the main problem?",
                        "Which feature would you build first given a short deadline?",
                        "What approach would you choose if the project had to run on a college laptop?") + extra,
                        "The goal would be [need]. I would choose [approach] because [constraint]. My first step would be [action].",
                        SITUATION, DESIGN, plan),
                ask("Debugging", pick(variant,
                        "What failure might a user encounter and how would you test a fix?",
                        "How would you handle and test an invalid input?",
                        "How would you diagnose and verify a repair for a slow response?"),
                        "I would reproduce [problem], then change [component] because [reason]. I would test the fix with [input].",
                        FAILURE, FIX, VERIFY),
                ask("Evidence", pick(variant,
                        "How would you demonstrate that the project solves the intended problem?",
                        "Which test results would you present to justify the design?",
                        "How would you compare the prototype with the current process?"),
                        "I would compare [outcome] in a demo with [baseline] because [reason]. I would show only results I measure.",
                        plan, VERIFY, EVIDENCE)), "RULE_BASED");
    }

    record Topic(String label, String question, String answer, String first, String keywords1, String second, String keywords2, String failure) {}
    private static final Topic DEFAULT = new Topic("Input validation", "How would you validate an email submitted through a form?",
            "I would use client feedback and repeat validation on the server because a client can skip local checks.",
            "Client", "browser|client|frontend|ui", "Server", "server|backend|api", "an invalid form submission");
    private static final Map<String,Topic> TOPICS = Map.of(
            "Java Backend Developer", new Topic("Transactions", "Two students try to reserve the last seat. How would you prevent a double booking?",
                    "I would use one transaction and a conditional update that requires a free seat. I would check the affected row count because a second request must fail after the first takes the seat.",
                    "Concurrency control", "lock|locking|version|transaction|atomic|synchronized|constraint|unique", "Write condition", "check|condition|where|available|conditional|update|count|conflict", "duplicate bookings after a retry"),
            "Frontend Developer", new Topic("React state", "How would you build a search box that stays responsive when network replies arrive out of order?",
                    "I would use local state for the input and cancel the previous request when the query changes because a stale response could replace newer results.",
                    "Input handling", "state|input|query|debounce|change", "Stale replies", "cancel|ignore|abort|abortcontroller|stale|latest|id", "old results replacing recent ones"),
            "Full Stack Developer", new Topic("API validation", "Where would you validate an event registration form and why?",
                    "I would use browser validation for immediate feedback and repeat it on the server because a caller can bypass the UI.",
                    "Client", "browser|client|frontend|ui|react", "Server", "server|backend|api|controller", "invalid submissions reaching the database"),
            "AI/ML Engineer", new Topic("Generalisation", "A classifier performs well during training and poorly on new examples. How would you investigate?",
                    "I would compare training and validation performance and check for overfitting. I would use a simpler model because a very flexible model can memorise noise.",
                    "Evaluation", "validation|test|holdout|split|evaluation", "Possible cause", "noise|overfit|overfitting|shift|leakage|variance|memorise|memorize", "incorrect predictions on new examples"),
            "Generative AI Developer", new Topic("Grounding", "How would you keep a syllabus chatbot from inventing deadlines?",
                    "I would retrieve matching passages from the official syllabus and require a citation because each date needs evidence. Without a matching passage, I would abstain.",
                    "Retrieval", "search|retrieve|retrieval|rag|embeddings|passages", "Evidence", "citation|citations|source|evidence|abstain|cite|refuse", "unsupported answers from the chatbot"),
            "Data Analyst", new Topic("Joins", "A sales total doubles after a SQL join. How would you diagnose it?",
                    "I would check for duplicate keys on both tables because each extra match multiplies rows. I would use aggregation at the intended grain before joining.",
                    "Join cardinality", "duplicate|duplicates|keys|grain|multiplicity|many|rows", "Grouping", "group|count|aggregate|aggregation|sum|distinct", "a missing row after a join"),
            "Data Scientist", new Topic("Experiments", "How would you decide whether a new study reminder improves completion?",
                    "I would use random assignment to a reminder group and a control group because self-selection could bias the comparison. I would measure completion rate over the same week.",
                    "Experiment design", "control|random|randomise|randomize|randomly|randomisation|randomization|experiment", "Measure", "metric|rate|measure|percentage|proportion", "a missing outcome in an experiment"),
            "Cloud Engineer", new Topic("Access policy", "How would you give a reporting service safe access to one storage bucket?",
                    "I would use a service role with read-only permission scoped to that bucket because the reporting job never writes data. I would avoid long-lived keys.",
                    "Identity", "identity|service|role|iam|account", "Scope", "read|bucket|policy|scope|least|permission|permissions", "an access denied error after deployment"),
            "DevOps Engineer", new Topic("Rollbacks", "How would you release a new service version while limiting disruption?",
                    "I would use a canary deployment, monitor errors and roll back if they rise because only a small subset of users should see the first change.",
                    "Rollout", "canary|rolling|blue|gradual|staged", "Recovery", "rollback|revert|roll|restore|monitor|monitoring", "a deployment that increased errors"),
            "Android Developer", new Topic("Lifecycle", "How would you keep a form intact when the device rotates?",
                    "I would use a ViewModel for screen state because it survives activity recreation. I would save small fields with SavedStateHandle for process death.",
                    "State", "state|viewmodel|remembersaveable|savedstatehandle|bundle", "Lifecycle", "rotation|activity|lifecycle|recreation|process|configuration", "a form losing data on rotation"));
}
