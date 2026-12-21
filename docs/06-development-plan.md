# 6 · Step-by-step development plan

Each numbered row is one learning module. Work down the table in order. Start with a small test, build the server contract and UI together, verify the behaviour and commit a working checkpoint. Each lesson should include a purpose, precise file paths, complete changes, a request trace, test cases, run instructions and common fixes.

## Phase 1 · Career planning

| Module | What to build | How to know it works |
|---|---|---|
| 01 · Project setup | Maven Wrapper, Spring Web MVC, typed public health endpoint, OpenAPI, Vite, React Router, Tailwind, Axios and a responsive landing page | See the API connect, stop it to see a recoverable error, restart and retry. Run both test suites. |
| 02 · Database | Compose for PostgreSQL with pgvector, environment-based connection settings, JPA, Flyway and skill catalogue migration | Start from an empty volume. Check migration history, unique skill slugs and an integration query. Restart without duplicate seed rows. |
| 03 · Authentication | Account and session migrations, BCrypt, registration and login forms, JWT, refresh rotation, secure logout, protected routes and account deletion | Duplicate email fails, wrong password reveals no details, a logged-out token stops working, and two accounts cannot read one another's data. |
| 04 · Onboarding | Save a multi-step draft with progress, full name, degree, branch, year, skills and proficiency, interests, preferred paths, daily hours, goals and target date. Profile settings reuse these fields. | Resume a partial draft after login. Check invalid dates, zero hours and duplicated skills. Complete a profile and reload it. |
| 05 · Recommendations | Seed the ten reviewed career paths and requirements. Implement top-three ranking in Java. Add Spring AI Gemini for structured explanations, priorities and context. Allow a student to select a path. | Assert exact results for an example profile, ties and missing evidence. Simulate malformed JSON, no key, timeout and 429. Ranking and coverage must stay identical. |
| 06 · Skill gaps | Derive learned, in-progress, missing and additional skills. Add skill cards, labelled progress bars and Recharts. | Reconcile the chart with the skill rows. Optional skills must never change required coverage. |
| 07 · Roadmap | Create monthly milestones, weekly goals and daily checkable tasks with time estimates, exercises, mini projects, revision and reviewed resources. Save the graph, completion and study logs. | Reject cycles, blocked checkoffs and stale edits. Reload a plan, check next action, simulate an impossible date and verify no double counting. |
| 08 · Dashboard | Build the signed-in layout, greeting, selected role, coverage, roadmap completion, today's tasks, weekly activity, pending skills, next action and upcoming milestones. | A fresh account shows a useful empty state. Updating a task changes the correct student's dashboard. Check the local-day boundary. |

**Initial catalogue** includes Java Backend Developer, Frontend Developer, Full Stack Developer, AI/ML Engineer, Generative AI Developer, Data Analyst, Data Scientist, Cloud Engineer, DevOps Engineer and Android Developer.

## Phases 2–4 · Expansion

| Phase and module | Build and verify |
|---|---|
| 2 · 09 Résumé analyser | Validate PDF type, size, page count, parse limits and consent. Detect missing skills, sections, grammar and unclear language. Rewrite only supported project or experience claims. Test malicious document instructions and refusal of external processing. |
| 2 · 10 Job description analyser | Extract required and preferred skills, qualifications, experience and responsibilities. Compare against the profile and build a preparation plan. Mark unstated requirements as unknown. |
| 2 · 11 Projects | Use current skills, interests and the selected path to suggest problems, features, stack, difficulty, database and milestones. Verify save, unsave and private retrieval. |
| 3 · 12 Retrieval | Ingest reviewed resources, create embeddings and test retrieval and source IDs against known queries. Rebuild the index on a model change. |
| 3 · 13 Career mentor | Combine retrieval with profile, skill gaps, completed work, roadmap and bounded private conversational memory. Test tool scoping, empty retrieval, real citations and two users asking the same question. |
| 3 · 14 Mock interviews | Ask one technical, HR, résumé or project question per turn at the student's level. Assess correctness or relevance, supporting evidence, clarity and reasoning on a published 0–3 scale per criterion. Provide feedback, an improved answer and weak topics. Compare history only under compatible rubrics. |
| 4 · 15 Adaptive roadmap | Reschedule around changed daily hours, exams and pauses. Verify unchanged completed work and valid dependencies. Explain a shortfall and show a feasible date when available. |
| 4 · 16 Verification and analytics | Keep skill checks separate from self-ratings. Compare study time, completions and rubric trends with accessible charts. Verify skipped and empty periods. |
| 4 · 17 Release | Run regression, migration, privacy, security, accessibility and browser tests. Build containers, configure secrets and TLS, automate checks in GitHub, test backups and restore, then deploy to an approved target. |

## Demonstration checkpoints

At the end of Phase 1, register a student, complete onboarding, explain a fraction by hand, choose a role, check off a task and show the dashboard update after a reload. Repeat with Gemini unavailable. At the final demonstration, also show a private interview, a mentor citation, exam rescheduling and deletion of a test account. Use synthetic test fixtures only in tests or an explicitly labelled demo environment.
