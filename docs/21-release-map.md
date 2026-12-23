# 21 · Placement demo and implementation map

## Five minutes with PrepToPlaced

Use a fictional student. The demo can run locally with Java 21 and no external AI key.

| Time | Demo | What to explain |
| --- | --- | --- |
| First minute | Choose Java Backend Developer, no Java rating, 15 minutes a day, and an exam tomorrow. Open Career explorer and compare the first three roles. | Java divides the number of requirements at target by the total required. Career preferences and interests order the choices. Year and goal keywords influence practice suggestions. |
| Second minute | In My roadmap, record 10 minutes of the first 45-minute exercise. Preview an earlier deadline. | Five minutes remain today. Tomorrow is excluded. The next two study days each get 15 minutes. Saving the task and activity runs in one transaction. |
| Third minute | In Skill gaps, answer three questions. Review your mistakes and practise a missed topic. Open Study insights. | A skill rating, a practice result and minutes studied are different measurements. The server grades the check. |
| Fourth minute | Try Job analyser’s sample posting. Check a missing skill, refresh and reopen the saved plan. | The application stores the comparison and checklist. It discards the posting. The job checklist uses its own study budget estimates. |
| Final minute | Open a named mentor chat and ask for a next step. Inspect a reading. Start a mock interview from a project idea or one reviewed résumé line. | Separate approved and private turns. Identify the response source in the UI. The interview score counts rubric keywords and has no hiring interpretation. |

## What runs where

| Phase | React under `frontend/src/` | Java under `backend/src/main/java/in/preptoplaced/` | Persistent data |
| --- | --- | --- | --- |
| 1 | `pages/Auth.jsx`, `planner/`, `pages/Dashboard.jsx` | `security/`, `repository/`, `planner/`, `controller/ExplanationController.java` | Accounts, sessions, profiles, career catalogue, recommendations, tasks and logs |
| 2 | `placement/` | `placement/` | Skills detected, comparison metadata, job preparation tasks and saved project briefs |
| 3 | `coach/` | `coach/`, `ai/` | Encrypted mentor and interview content, public readings and optional public vector caches |
| 4 | `planner/DeadlineCheck.jsx`, `planner/RecordSession.jsx`, `Quiz.jsx`, `insights/` | `planner/StudyCalendar.java`, `quiz/`, `controller/InsightsController.java` | Partial effort, exam days, submitted answers and date-based aggregates |

The original design chapters record the plan. The working implementation groups features by domain, uses a JPA repository for accounts and Spring JDBC for the remaining SQL. The current HTTP contract is generated from the running controllers at `/v3/api-docs`. The ER diagram in `docs/current-schema.md` follows the ten Flyway scripts in `backend/src/main/resources/db/migration/`.

## Reproduce the checks

Run the README build from a clean checkout. The Java tests use isolated H2 databases and mocked Gemini calls. Frontend tests use Vitest. The tagged release workflow builds the app, starts the JAR, checks the UI and health endpoint, packages tracked source and the JAR and publishes checksums.

For the optional PostgreSQL upgrade test, use an **empty disposable database** on PostgreSQL 17 with pgvector installed. The test creates tables and sample data. Its user needs permission to create the vector extension. Set `TEST_POSTGRES_URL` to a JDBC URL, `TEST_POSTGRES_USER` to a test user and `TEST_POSTGRES_PASSWORD` to its password in the terminal. In `backend` run `./mvnw -Dtest=PostgresUpgradeIT test` or `.\mvnw.cmd -Dtest=PostgresUpgradeIT test` on Windows. Use a fresh database for every run.

`backend/src/test/java/in/preptoplaced/ai/PostgresUpgradeIT.java` migrates through V6, inserts a previous-format chat, upgrades to the latest schema and checks the message and ownership. It runs real PostgreSQL cosine searches using simulated embedding vectors and verifies that an application restart reuses public reading vectors. It does not validate an external provider account. A vector extension error usually means the database server needs pgvector installed, or the test user lacks extension creation privileges.

For a public deployment, follow the security checklist in the README. The local launcher, private preview and Docker examples support learning and project demonstrations.
