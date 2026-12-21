# 1 · System architecture

**PrepToPlaced** helps Indian college students choose a technical role, identify evidence of skills they have and plan the work that remains before placements. The student makes the final choice. No feature predicts a job offer.

## Start with a modular monolith

Keep one Java application with clearly separated responsibilities, one React client and one PostgreSQL database. One service can update a task and its roadmap version in the same transaction. A student can debug the whole request with a single Java debugger. We can isolate slower AI operations behind interfaces without operating several servers.

```mermaid
flowchart TD
  UI["React · Router · Tailwind · Recharts"] -->|Axios and JSON| API["Spring MVC · DTOs · validation"]
  API --> S["Java services · ownership and business rules"]
  S --> R["Spring Data JPA · Hibernate"]
  R --> DB[("PostgreSQL · Flyway")]
  S --> A["AI adapter · consent and validation"]
  A --> G["Gemini through Spring AI"]
  A --> V["Curated retrieval · pgvector"]
  V --> DB
  S --> F["Local rule-based guidance"]
```

**This checkpoint** connects the browser to one public controller. There is no student data yet. Later, Spring Security checks the access token and session before private controllers run. Controllers validate request DTOs, services enforce policy, repositories load the current student's data, and mappers return only approved fields. A global handler maps failures to Problem Details. The browser never connects directly to PostgreSQL or Gemini.

## A decision the student can reproduce

Proposed first algorithm, open to tuning against real student feedback. Use consistent skill IDs and a four-level scale (1 beginner, 2 working, 3 independent, 4 advanced). An absent rating means missing. For each career, separate additional skills, then count a required skill only when the student's level reaches the target.

**Coverage = 100 × required skills at target / total required skills.** A lower rating is in progress. Show the fraction with the percentage and round only for display. A path with no requirements is unavailable. Validate the catalogue has at least three eligible paths before publishing recommendations.

For example, suppose a practice role requires Java at 3, SQL at 2, Git at 2 and testing at 2. A student reports Java 3, SQL 1 and Git 2. The result is **2 of 4, or 50% coverage**. SQL needs work, testing is missing, and an optional Docker skill cannot change this fraction.

Rank by explicit preference first, then number of matching interests using a reviewed interest-to-career mapping, then exact coverage, then shorter estimated remaining effort and finally stable career slug. Label why each path ranked where it did. If a student has no preferences or recorded skills, explain the limited evidence and invite them to refine their interests. Return three paths with descriptions, requirements, gaps, learning priorities and duration. Use branch, year and goals as context for examples, without excluding anyone by degree.

## From gaps to a study calendar

1. Build the prerequisite graph for outstanding skills. Deduplicate shared prerequisites, remove mastered work and reject cycles. Split work into topics, assignments, small projects and revision with reviewed resources and estimated minutes.
2. Sort ready tasks by prerequisite order, priority and stable ID. Allocate them within the daily budget, splitting large tasks at meaningful exercise boundaries. Group by week and monthly milestone. Save tasks and edges together.
3. Compare estimated effort with available dates. For example, 900 minutes with 60 minutes per day needs at least 15 available days. With only 12 days, show a shortfall of 180 minutes and offer a later target or a feasible increase in daily time. The actual scheduled finish accounts for indivisible tasks and breaks.
4. Compute completion from checked tasks divided by all tasks. Show an empty state for no plan. Recommend the first unfinished task whose dependencies are complete and whose duration fits today's remaining minutes. If none fits, offer the next available date. Use logged study time for the budget and activity charts.
5. In Phase 4, re-plan only unfinished work when exams, pauses or available time change. Preserve completed tasks and history. Explain an impossible deadline, including an indefinite pause with no known restart.

## Where generative AI helps

- **Phase 1** gives Gemini a minimal profile summary and computed evidence. Accept explanations and study suggestions only. Return Java-owned counts, ranks, deadlines and resource links separately, so a model cannot override them.
- **Phase 2** uses bounded PDFBox extraction. Treat uploaded text, job descriptions and retrieved passages as untrusted data. Obtain informed, purpose-specific opt-in before sending personal résumé material outside the app. Allow local analysis without it. Reject new claims about the student's experience and never generate fake openings or resource links.
- **Phase 3** retrieves reviewed source chunks by embedding similarity in pgvector. Supply the chunks, recent private messages and permitted profile context to Spring AI. Map citation IDs to retrieved URLs, reject unknown IDs and admit missing evidence. Restrict function calls to small read-only operations like fetching the signed-in student's next task. Bind identity server-side and validate tool arguments. Never execute arbitrary model output.
- **All AI calls** stay in Java. Load server secrets from the environment. Set timeouts, quotas and bounded retries for transient failures. Cache validated answers by owner, input version, model and prompt version. Validate JSON shape, required fields, value ranges, evidence and references before saving. If generation fails, show a clearly labelled **Rule-based guidance** result with its limitations. An outage cannot alter a student's progress.

## User experience and trust

Design for keyboard users, narrow phones, tablets and desktops. Keep visible focus, labelled fields, reduced motion, text equivalents for charts, high-contrast light and dark themes, loading feedback, helpful empty states and recoverable errors. The signed-in pages will use a collapsible sidebar and mobile menu. Every dashboard number must trace back to a query. Use separate empty and unavailable states.

Use BCrypt, short-lived signed JWTs, revocable sessions and rotated refresh cookies. Scope every private read and write by the authenticated user, redact logs, encrypt private history at rest, protect transit with TLS, and support account deletion. The API and database chapters explain how these checks fit together.
