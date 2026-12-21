package in.preptoplaced.placement;

import java.util.*;

record ProjectBrief(String id, String title, String career, String difficulty, String problem,
                    List<String> features, List<String> stack, String database, List<String> milestones,
                    String focus) {
    private record Idea(String title, String problem, String input, String outcome, String test,
                        String tools, String storage) {}

    private static final Map<String,List<Idea>> ROLES = Map.of(
        "Java Backend Developer", List.of(
            new Idea("Library fine calculator", "Students cannot check a late fee before returning a book.",
                    "Accept due and return dates", "Apply a configurable daily fee and cap", "Test early returns and the cap boundary.",
                    "Java|JUnit", "Use in-memory test cases first. SQLite can store loan dates and fee rules."),
            new Idea("Lab booking API", "Students claim the same lab slot at the same time.",
                    "Validate booking requests", "Prevent overlapping reservations", "Send two concurrent bookings and check that only one succeeds.",
                    "Java|Spring Boot|REST APIs|SQL|JUnit", "PostgreSQL with rooms, slots and a unique reservation per slot."),
            new Idea("Placement notification queue", "Students can receive duplicate reminders when a placement notice is retried.",
                    "Schedule reminders for fictional events", "Retry failed deliveries without sending a duplicate", "Stop the worker after a simulated delivery and check recovery.",
                    "Java|Spring Boot|SQL|Docker|JUnit", "PostgreSQL outbox with a unique delivery key and an attempt log.")),
        "Frontend Developer", List.of(
            new Idea("Fest programme filter", "Students struggle to find workshops that fit their free hours.",
                    "Filter event cards by day and track", "Show a clear result count", "Check keyboard access and zero results.",
                    "HTML|CSS|JavaScript", "Use a static JSON file and local storage for favourites."),
            new Idea("Accessible timetable", "A static timetable is hard to navigate on a small screen.",
                    "Build keyboard-friendly filters", "Keep subject selections across reloads", "Check screen-reader labels and narrow layouts.",
                    "HTML|CSS|React|JavaScript", "IndexedDB for offline schedules and filter choices."),
            new Idea("Offline form builder", "Club organisers lose long registration drafts on poor connections.",
                    "Create and reorder accessible fields", "Restore offline drafts and resolve version conflicts", "Open two tabs and recover conflicting edits.",
                    "React|TypeScript|CSS|REST APIs", "IndexedDB with schema versions and a pending change queue.")),
        "Full Stack Developer", List.of(
            new Idea("Club event board", "Event notices are scattered across student groups.",
                    "Create an event form", "Fetch upcoming events in date order", "Check a past date and an empty list.",
                    "HTML|JavaScript|Java|Spring Boot", "H2 with an events table for timestamps and rooms."),
            new Idea("Campus exchange", "Students need a way to list textbooks and reserve a copy.",
                    "Build a searchable listing form", "Prevent conflicting reservations", "Check that two users cannot reserve the same book.",
                    "React|Java|REST APIs|Spring Boot|SQL", "PostgreSQL with listings and one active reservation per book."),
            new Idea("Internship review portal", "Project reports move between students and faculty without a reliable review history.",
                    "Track revisions and approvals by role", "Show version history and prevent stale approvals", "Check permissions with two test accounts and a stale revision.",
                    "React|Java|Spring Boot|SQL|Docker", "PostgreSQL for submissions, revision numbers and review events.")),
        "AI/ML Engineer", List.of(
            new Idea("Study time baseline", "Students lack a baseline for estimating worksheet duration.",
                    "Create synthetic worksheets with topic and length", "Compare a mean and a linear model", "Score both models on the same held-out worksheets.",
                    "Python|Pandas|Statistics", "CSV files for the sample and the train/test split."),
            new Idea("Support ticket classifier", "A student help desk sorts every support request by hand.",
                    "Label synthetic support tickets", "Compare predictions with a majority baseline", "Inspect errors by category on a held-out set.",
                    "Python|Machine Learning|Pandas|Statistics", "SQLite for labelled examples and prediction runs."),
            new Idea("Waste sorting assistant", "Campus bins collect mixed recyclables when labels are unclear.",
                    "Train an image classifier on consented object photos", "Flag uncertain items for human review", "Measure errors on new lighting conditions and document limits.",
                    "Python|Deep Learning|Machine Learning|Docker", "PostgreSQL for file references, labels and model versions.")),
        "Generative AI Developer", List.of(
            new Idea("Flashcard workshop", "It is slow to convert public lesson notes into revision questions.",
                    "Accept a short passage", "Generate a question and an exact supporting quote", "Reject invented quotes and malformed JSON.",
                    "Java|Generative AI|Spring AI", "H2 for approved cards and their source excerpts."),
            new Idea("Syllabus Q&A", "Students struggle to find course rules in long documents.",
                    "Index a public course handbook", "Cite matching paragraphs or abstain", "Ask an unsupported question and check the fallback.",
                    "Java|Spring Boot|Spring AI|RAG", "PostgreSQL with pgvector for indexed passages."),
            new Idea("Course answer evaluator", "Teams need to detect unsupported answers after changing a retrieval pipeline.",
                    "Build a labelled set of questions and source passages", "Compare two retrieval settings against the same evidence", "Include unanswerable cases and review false positives manually.",
                    "Java|Spring AI|RAG|Generative AI|SQL", "PostgreSQL with pgvector for source versions and evaluation runs.")),
        "Data Analyst", List.of(
            new Idea("Club budget tracker", "Student organisers cannot see which event category is over budget.",
                    "Clean a sample expense sheet", "Compare category totals with planned spending", "Reconcile the totals and flag duplicate receipts.",
                    "Excel|Statistics", "Store expenses and budgets on separate workbook sheets."),
            new Idea("Canteen demand dashboard", "The canteen lacks a daily breakdown of unsold meals.",
                    "Clean synthetic meal logs", "Chart waste by day and menu", "Compare dashboard totals with the original rows.",
                    "SQL|Excel|Power BI|Data Visualisation", "PostgreSQL for dated meal counts, costs and menus."),
            new Idea("Placement funnel audit", "A campus team cannot explain discrepancies between application and interview counts.",
                    "Model synthetic applications and stage changes", "Visualise progression by cohort and stage", "Verify stage totals when one application has repeated interviews.",
                    "SQL|Power BI|Statistics|Data Visualisation", "PostgreSQL with application and stage event tables.")),
        "Data Scientist", List.of(
            new Idea("Study habit explorer", "Students want to understand variation in daily practice time.",
                    "Create synthetic study logs", "Compare medians and spreads across weekdays", "Measure the effect of an outlier on each statistic.",
                    "Python|Pandas|Statistics", "CSV with dates and practice minutes."),
            new Idea("Library footfall forecast", "The library needs to plan study seats during exams.",
                    "Create lagged features from daily counts", "Compare forecasts against the previous week", "Evaluate on later dates and check for leakage.",
                    "Python|Statistics|Pandas|Machine Learning", "SQLite to preserve dated observations and forecasts."),
            new Idea("Reminder experiment lab", "A student club needs evidence before changing reminder schedules.",
                    "Simulate random assignment to reminder groups", "Estimate effect size and uncertainty across trials", "Run a no-effect simulation and measure false positives.",
                    "Python|SQL|Statistics|Data Visualisation", "PostgreSQL with anonymised assignment and outcome records.")),
        "Cloud Engineer", List.of(
            new Idea("Static site deployment plan", "A club needs a reproducible way to publish its festival brochure.",
                    "Prepare a static site and cache rules", "Simulate a deployment on a local web server", "Check a missing page and verify cache headers.",
                    "Linux|Networking", "Static files and local access logs are sufficient."),
            new Idea("College fest status page", "Organisers need to know when registration goes down.",
                    "Collect local service health checks", "Show incidents and recovery timestamps", "Stop a test service and verify a single outage is logged.",
                    "Linux|Networking|Docker|AWS", "PostgreSQL for health checks and incident windows."),
            new Idea("Backup recovery rehearsal", "A student team has never checked whether its backups can be restored.",
                    "Model isolated storage and access rules", "Restore synthetic records into a local replica", "Measure recovery time and compare restored rows with the original.",
                    "Linux|AWS|Terraform|Docker", "PostgreSQL snapshots with a local object storage emulator.")),
        "DevOps Engineer", List.of(
            new Idea("Build log summary", "Students spend too long scanning logs for failing tests.",
                    "Parse saved build logs", "Group failures by module", "Test empty logs and interrupted builds.",
                    "Linux|Git", "Store local fixtures in text files and summaries in CSV."),
            new Idea("Release health monitor", "Student clubs ship changes without tracking failed releases.",
                    "Collect CI test outcomes", "Flag releases that need rollback", "Simulate a failed build and verify release blocking.",
                    "CI/CD|Git|Docker|Linux", "SQLite for build IDs, commit references and results."),
            new Idea("Canary deployment simulator", "A club wants to reduce downtime during software upgrades.",
                    "Run two versions of a local service", "Switch traffic using a health threshold", "Inject a controlled test failure and demonstrate automatic rollback.",
                    "Docker|Kubernetes|Networking|CI/CD", "PostgreSQL for deployment versions and health samples.")),
        "Android Developer", List.of(
            new Idea("Pocket checklist", "Students forget items needed for practical sessions.",
                    "Create a checklist by lab subject", "Remember checked items after closing the app", "Rotate the phone and reopen the app to verify state.",
                    "Kotlin|Android|Jetpack Compose", "DataStore for local checklist preferences."),
            new Idea("Offline study tracker", "Students on a commute lose progress when their connection drops.",
                    "Create a study timer", "Restore sessions after app restart", "Check a timer across rotation and process recreation.",
                    "Kotlin|Android|Jetpack Compose", "SQLite via Room for local study sessions."),
            new Idea("Field survey sync", "Student survey teams collect results in areas with intermittent connectivity.",
                    "Queue synthetic responses offline", "Retry synchronisation and resolve conflicting changes", "Reconnect after duplicate retries and verify one record per response.",
                    "Kotlin|Android|Jetpack Compose|REST APIs", "Room with a pending sync queue and stable response identifiers."))
    );

    static List<ProjectBrief> recommend(Comparison student) {
        var ideas = ROLES.get(student.career());
        return List.of(brief(student,ideas.get(0),"starter","Beginner"),
                brief(student,ideas.get(1),"main","Intermediate"),
                brief(student,ideas.get(2),"challenge","Advanced"));
    }

    private static ProjectBrief brief(Comparison s, Idea idea, String key, String difficulty) {
        String prefix = s.career().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "-");
        var stack = Arrays.asList(idea.tools().split("[|]"));
        var known = stack.stream().filter(t -> s.levels().getOrDefault(t,0).intValue() >= 2).findFirst();
        var focus = stack.stream().min(Comparator.comparingInt(t -> s.levels().getOrDefault(t,0).intValue())).orElseThrow();
        String start = known.map(t -> "Begin with " + t + ". ").orElse("");
        String goal = known.isPresent() && known.get().equals(focus) ?
                "Explain one design choice in " + focus + "." : "Practise " + focus + " with a small example.";
        String extension = s.interests().stream().map(EXTENSIONS::get).filter(Objects::nonNull).findFirst()
                .orElse("Record a short demo showing the expected result.");
        return new ProjectBrief(prefix+"-"+key,idea.title(),s.career(),difficulty,idea.problem(),
                List.of(idea.input(),idea.outcome()),stack,idea.storage(),
                List.of("Use your first " + Math.min(60,s.minutes()) + " minutes to sketch an example and expected result.",
                        idea.input()+".",idea.outcome()+".",idea.test(),extension),start+goal);
    }

    private static final Map<String,String> EXTENSIONS = Map.ofEntries(
        Map.entry("Design","Sketch the main screen and test it with a classmate."),
        Map.entry("Web development","Create a small web view of one result."),
        Map.entry("User experience","Ask a classmate to complete one task and note where they hesitate."),
        Map.entry("Backend","Write an integration test covering one invalid input."),
        Map.entry("APIs","Document an example API request, response and error."),
        Map.entry("Mobile apps","Show how one result would look on a small screen."),
        Map.entry("Data","Provide a small dataset and describe its limitations."),
        Map.entry("Visualisation","Use a labelled chart to explain one result."),
        Map.entry("Automation","Automate one repeatable check."),
        Map.entry("Mathematics","Show a worked example and verify it by hand."),
        Map.entry("Business","Compare the cost and benefit of one design choice."),
        Map.entry("Infrastructure","Diagram how you would run the project on a shared server."),
        Map.entry("Networking","Draw the data flow and identify one possible connection failure."),
        Map.entry("AI","Explain whether a model would improve on a rule-based approach."),
        Map.entry("Language models","Draft a prompt for explaining a result and check it against the evidence."),
        Map.entry("Cloud","Estimate the hosting requirements before deploying anything."),
        Map.entry("Problem solving","Describe an alternative approach and explain the trade-off."));

    static List<String> approvedInterests(Comparison s) {
        return s.interests().stream().filter(EXTENSIONS::containsKey).toList();
    }
}
