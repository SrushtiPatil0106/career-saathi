package in.preptoplaced.coach;

import java.util.List;
import java.util.Map;
import in.preptoplaced.coach.Practice.Topic;

/** More scenarios for the second and third technical rounds in each career. */
final class TechnicalTopics {
    static Topic select(String career, int variant, Topic first) {
        var options = ALTERNATIVES.get(career);
        return variant == 0 || options == null ? first : options.get(variant - 1);
    }

    private static final Map<String,List<Topic>> ALTERNATIVES = Map.of(
        "Java Backend Developer", List.of(
            new Topic("Pagination", "How would you return a stable page of recent applications from a large SQL table?",
                "I would use a limit and order by submission time and a unique ID because two submissions can share a timestamp. For deep pages I would use a cursor containing both values.",
                "Page size","limit|size|pageable|cursor","Stable ordering","order|sort|unique|id|timestamp","a record repeated on two consecutive pages"),
            new Topic("Validation", "How would you handle a negative study duration in a Spring Boot request?",
                "I would use a validation annotation such as @Min on the request and return HTTP 400 with a field error because the client needs actionable feedback.",
                "Input check","validation|min|positive|valid|constraint","Error response","400|bad request|error|response","an invalid duration being persisted")),
        "Frontend Developer", List.of(
            new Topic("Accessibility", "How would you make a registration dialog usable from a keyboard?",
                "I would use a native dialog with labelled controls and move focus inside because tabbing must stay in the dialog. I would test Escape and restore focus on close.",
                "Keyboard","tab|keyboard|escape","Focus management","focus|autofocus|restore","a keyboard user getting stuck after closing the dialog"),
            new Topic("Forms", "How would you prevent double submission while a form is saving?",
                "I would use a pending flag to disable the submit button and handle errors before allowing a retry because a second click could duplicate work.",
                "Pending state","loading|disable|pending|state","Error path","error|retry|finally|failure","a submit button staying disabled after a network error")),
        "Full Stack Developer", List.of(
            new Topic("Conflicting edits", "Two tutors edit the same course. How would you avoid losing a change?",
                "I would use a version field on each update and return a conflict when it is stale because the UI should let the tutor review and merge edits.",
                "Concurrency","version|etag|lock","Conflict handling","409|412|conflict|merge|reload","one tutor overwriting another tutor's changes"),
            new Topic("Data loading", "How would you deliver a catalogue without loading every row in the browser?",
                "I would use pagination in the API and show a loading state in the browser because only a small amount of data is visible at once.",
                "API","pagination|limit|cursor|page","Browser","loading|ui|browser|client","a filter showing only matches from the first page")),
        "AI/ML Engineer", List.of(
            new Topic("Class imbalance", "How would you evaluate a model that flags rare faulty components?",
                "I would use recall and precision because accuracy can look good even when every fault is missed. I would compare thresholds on a validation set.",
                "Error trade-off","precision|recall|false|f1","Evaluation","threshold|validation|test|baseline","a fault detector missing most real faults"),
            new Topic("Data leakage", "How would you prevent information leaking across train and test sets during preprocessing?",
                "I would split the data first and fit the scaler on the training set because the test distribution must remain unseen.",
                "Separation","split|partition|holdout","Preprocessing","fit|scaler|transform|pipeline","a test score collapsing on a fresh dataset")),
        "Generative AI Developer", List.of(
            new Topic("Structured responses", "What would you do when a model returns invalid quiz JSON?",
                "I would use a schema and validate every field because parsing alone cannot check allowed values. I would fall back to a checked question bank.",
                "Output validation","schema|validate|validation|parser","Recovery","retry|fallback|fall back|reject|bank","a quiz with no correct option"),
            new Topic("Retrieval quality", "How would you measure whether a career assistant retrieves relevant passages?",
                "I would use labelled queries with known relevant passages and check recall in the top results because poor retrieval can undermine a good answer model.",
                "Reference set","labelled|labeled|reference|known|expected","Measurement","recall|precision|rank|top","a correct source being ranked below unrelated readings")),
        "Data Analyst", List.of(
            new Topic("Missing data", "How would you handle blank salary entries in a placement report?",
                "I would count nulls separately and use the median of reported salaries because a missing value is different from zero.",
                "Missing values","missing|null|nulls|blank","Summary","median|mean|count|average","a salary chart showing an unexpected spike at zero"),
            new Topic("Cohorts", "How would you compare placement rates between two graduating classes?",
                "I would use the same eligibility criteria in both classes and count distinct placed students because a person can receive multiple offers.",
                "Denominator","eligible|eligibility|denominator|cohort","Unique people","distinct|unique|student|students","a reported placement rate above one hundred percent")),
        "Data Scientist", List.of(
            new Topic("Forecast validation", "How would you evaluate a forecast of daily canteen demand?",
                "I would use a time split and compare against the same weekday last week because random splits leak future information.",
                "Chronology","time|date|temporal|past|chronological","Baseline","baseline|weekday|week|naive","a forecast failing during exams"),
            new Topic("Outliers", "How would you investigate extreme values in a campus travel survey?",
                "I would check the original units and use a robust statistic such as the median because genuine long journeys should be retained.",
                "Data integrity","units|entry|source|original","Robust measure","median|robust|iqr|percentile","an extreme commute time dominating the average")),
        "Cloud Engineer", List.of(
            new Topic("Availability", "How would you keep a registration service available if a zone fails?",
                "I would use replicas across zones and health checks at a load balancer because traffic must move away from an unhealthy instance.",
                "Redundancy","replica|replicas|zones|redundancy","Routing","balancer|health|failover|routing","traffic still reaching a failed instance"),
            new Topic("Storage cost", "How would you reduce storage costs for rarely used lecture recordings?",
                "I would use lifecycle rules to archive older files and check retrieval cost because downloads can outweigh storage savings.",
                "Tiering","archive|tier|lifecycle","Access cost","retrieval|access|downloads|egress","an archive costing more than active storage")),
        "DevOps Engineer", List.of(
            new Topic("Build reproducibility", "How would you keep staging and production on the same build?",
                "I would pin dependencies and use the same immutable image digest in both environments because rebuilding can introduce differences.",
                "Dependencies","pin|lock|lockfile|version","Artifact","digest|immutable|artifact|image","a build succeeding locally and failing in CI"),
            new Topic("Observability", "How would you spot a slowdown after releasing a new API?",
                "I would use a latency percentile and compare it to an earlier baseline because a mean can hide slow requests.",
                "Signal","latency|duration|percentile|p95","Comparison","baseline|compare|before|threshold","slow responses despite a normal average")),
        "Android Developer", List.of(
            new Topic("Offline data", "How would a timetable screen keep working when connectivity drops?",
                "I would use a local Room cache and show the last successful sync because the timetable may be stale.",
                "Storage","room|local|cache|database","Freshness","sync|refresh|stale|timestamp","an outdated timetable after reconnection"),
            new Topic("Responsiveness", "How would you load a large photo while keeping an Android screen responsive?",
                "I would use a background dispatcher to decode the image and cancel the work when the screen closes because the result is no longer needed.",
                "Background work","background|dispatcher|coroutine|worker","Lifecycle","cancel|lifecycle|scope|viewmodel","a photo appearing on the wrong screen"))
    );
}
