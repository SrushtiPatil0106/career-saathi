# 3 · Database design

**Design for all four phases.** Module 1 does not create tables. Add only the tables needed at each step using versioned Flyway migrations in `backend/src/main/resources/db/migration/`. Let Hibernate validate the migrated schema. Test migrations on an empty PostgreSQL database and on the previous release.

Read the symbols next to each table to see how many rows can participate. A symbol is mirrored when it moves to the other end of a line. `||` means exactly one, `o|` means zero or one and `o{` means zero or many. In the tables, **bold** denotes the primary key. A multi-column key identifies a relationship. `?` means nullable. IDs are UUIDs unless a sequence number is shown. Use `date` for local study days and `timestamptz` for instants.

## Phase 1 · Identity and onboarding

```mermaid
erDiagram
  app_user ||--o{ auth_session : opens
  auth_session ||--o{ spent_refresh : rotates
  app_user ||--o{ request_receipt : submits
  app_user ||--o| student_profile : creates
  student_profile ||--o{ student_skill : reports
  skill ||--o{ student_skill : describes
  student_profile ||--o{ profile_interest : lists
  student_profile ||--o{ preferred_career : prefers
  career_path ||--o{ preferred_career : appears_in
  career_path |o--o{ student_profile : selected_by
```

| Table | Columns and constraints |
|---|---|
| app_user | **id**, email, password_hash, created_at. Unique index on `lower(trim(email))`. Store only the BCrypt hash. |
| auth_session | **id**, user_id, refresh_hash (unique), expires_at, revoked_at?. The JWT `sid` identifies this row. Store a digest of a high-entropy opaque refresh token, rotate on refresh and check session ownership, expiry and revocation on protected requests. |
| spent_refresh | **refresh_hash**, session_id, rotated_at. Move each old digest here during rotation. A replay revokes the linked session. Delete when that session expires. |
| request_receipt | **user_id, operation, idempotency_key**, request_digest, encrypted_result?, expires_at. Reserve the key before executing a retryable submission, then save its result. Expire receipts promptly and erase related results on deletion. |
| student_profile | **user_id**, full_name, degree, branch, academic_year, daily_minutes, career_goals, target_date, time_zone, onboarding_step, selected_career_id?, version. Default zone `Asia/Kolkata`. The selected career references career_path. |
| student_skill | **user_id, skill_id**, proficiency. One current rating per student and skill. |
| profile_interest | **user_id, interest**. Trim and case-normalise each interest before inserting. |
| preferred_career | **user_id, career_id**. A preference is separate from the single selected career. |

The profile key references app_user. All three link tables reference student_profile and use the same user key. Allow unanswered fields on a draft. When finishing onboarding, require all mandatory answers, a positive academic year, 1–1,440 available minutes per day and a future target in the student's time zone. Convert the hours entered once, at the boundary. A target that passes later remains valid history. Increment the profile version whenever matching inputs change, including changes to link tables.

## Phase 1 · Career matching

```mermaid
erDiagram
  career_path ||--o{ career_skill : specifies
  skill ||--o{ career_skill : defines
  skill ||--o{ skill_prerequisite : needs
  skill ||--o{ skill_prerequisite : precedes
  student_profile ||--o{ recommendation_run : requests
  recommendation_run ||--o{ career_recommendation : ranks
  career_path ||--o{ career_recommendation : suggested_as
```

| Table | Columns and constraints |
|---|---|
| skill | **id**, slug (unique), name. Use canonical IDs for matching. |
| career_path | **id**, slug (unique), name, description, active. Seed the ten initial paths through a migration. |
| career_skill | **career_id, skill_id**, required, target_proficiency, estimated_minutes (positive). Use the same bounded proficiency scale as student_skill. |
| skill_prerequisite | **skill_id, prerequisite_id**. Both reference skill. Reject self-links. |
| recommendation_run | **id**, user_id, input_version, catalogue_version, algorithm_version, created_at. Capture versions for reproducibility and reuse. |
| career_recommendation | **run_id, career_id**, rank, met_count, required_count, estimated_minutes, explanation, source. Unique `(run_id, rank)`, rank 1–3. Require `0 ≤ met_count ≤ required_count`, a positive denominator and nonnegative duration. |

A Java service writes the three distinct recommendations in one transaction after validating the catalogue. Counts record a **historical snapshot**. Compute live skill gaps by joining career_skill to the signed-in student's skills. Start from the career requirements and use a left join so a missing student_skill row stays visible. Keep additional skills out of the required denominator. Never store an AI-estimated chance of getting a job.

## Phase 1 · Learning and dashboard

```mermaid
erDiagram
  student_profile ||--o{ roadmap : owns
  career_path ||--o{ roadmap : guides
  roadmap ||--o{ milestone : groups
  milestone ||--o{ weekly_goal : contains
  weekly_goal ||--o{ roadmap_task : assigns
  skill |o--o{ roadmap_task : practises
  roadmap_task ||--o{ task_prerequisite : needs
  roadmap_task ||--o{ task_prerequisite : unlocks
  roadmap_task ||--o{ task_resource : uses
  learning_resource ||--o{ task_resource : linked_by
  roadmap_task ||--o{ learning_activity : records
```

| Table | Columns and constraints |
|---|---|
| roadmap | **id**, user_id, career_id, start_on, target_date, state, version. Check target_date ≥ start_on. Use a unique partial index on user_id for current plans (active or paused). |
| milestone | **roadmap_id, month_no**, title. Number study months from 1. |
| weekly_goal | **roadmap_id, week_no**, month_no, title. Reference milestone by `(roadmap_id, month_no)`. Number weeks across the whole plan. |
| roadmap_task | **roadmap_id, id**, week_no, skill_id?, title, instructions, kind, duration_minutes, scheduled_on?, completed_at?. Reference weekly_goal by `(roadmap_id, week_no)`. Require duration > 0. Use a null date for unscheduled work. |
| task_prerequisite | **roadmap_id, task_id, prerequisite_id**. Reference roadmap_task twice using the same roadmap_id. Require distinct task IDs. |
| learning_resource | **id**, title, url (unique), reviewed_at. Curated sources only. |
| task_resource | **roadmap_id, task_id, resource_id**. Link a task to a reviewed learning_resource. |
| learning_activity | **id**, roadmap_id, task_id, occurred_at, minutes. Reference the owned task by both key fields. Check 1–1,440 actual minutes. |

A dependency row means the prerequisite must be complete first. Reject cycles in both graphs with a topological sort before saving changes. Lock or version the parent plan during edits. A completion transaction checks ownership and prerequisites, sets completed_at once, and increments the roadmap version. Reopening a task must preserve valid dependencies. Reject the change if a completed task depends on it.

Compute progress from completed tasks over all tasks. With no tasks, return an empty state. Use actual learning_activity minutes grouped by local day for the weekly chart. A checked box does not prove the student spent the estimated time. No separate dashboard table is necessary.

## Phase 2 · Placement preparation

```mermaid
erDiagram
  student_profile ||--o{ resume_analysis : requests
  student_profile ||--o{ job_analysis : requests
  student_profile ||--o{ project_recommendation : receives
  career_path ||--o{ project_recommendation : targets
```

| Table | Columns and constraints |
|---|---|
| resume_analysis | **id**, user_id, created_at, provider?, purpose?, consented_at?, notice_version?, source, encrypted_report. External processing requires all four consent fields for this submission. |
| job_analysis | **id**, user_id, created_at, source, encrypted_report. The report includes requirements, gaps and preparation steps. |
| project_recommendation | **id**, user_id, career_id, created_at, source, encrypted_brief, saved_at?. Use saved_at to list saved projects. |

For generated outputs, store a validated, versioned response as a frozen report. Keep queryable relationships and state in columns. Use a constrained source value to distinguish AI from rule-based output. Validate the PDF locally, obtain consent **before** an external request, minimise identifying details and discard the PDF and raw text after processing. Request fresh consent before sending résumé material in a new interview.

## Phase 3 · Interviews, private memory and retrieval

```mermaid
erDiagram
  student_profile ||--o{ mock_interview : practises
  career_path ||--o{ mock_interview : targets
  mock_interview ||--o{ interview_answer : contains
  student_profile ||--o{ chat_session : starts
  chat_session ||--o{ chat_message : contains
  chat_message ||--o{ message_citation : cites
  resource_chunk ||--o{ message_citation : supports
  learning_resource ||--o{ resource_chunk : provides
```

| Table | Columns and constraints |
|---|---|
| mock_interview | **id**, user_id, career_id, type, rubric_version, started_at, ended_at?, provider?, purpose?, consented_at?, notice_version?. Validate type against technical, HR, résumé and project. Require a separate consent record on this row before external résumé reuse. |
| interview_answer | **interview_id, turn_no**, encrypted_question, encrypted_answer?, encrypted_feedback?, score?, answered_at?, source. A partial unique index on interview_id where answered_at is null permits only one pending question. Bound scores to the rubric. |
| chat_session | **id**, user_id, encrypted_title?, created_at. Every history lookup checks the owner. |
| chat_message | **session_id, sequence_no**, role, encrypted_content, created_at, source?. Require a positive sequence and a permitted role. |
| resource_chunk | **id**, resource_id, ordinal, body, embedding_model, embedding. Unique `(resource_id, embedding_model, ordinal)`. Use a pgvector dimension matching the embedding model. |
| message_citation | **session_id, sequence_no, chunk_id**. References chat_message by both key fields and resource_chunk by ID. |

Enable the vector extension before creating the embedding column. Map Spring AI retrieval to the curated collection. Add a cosine HNSW index when corpus size warrants it. Query compatible embeddings only. Keep private chats, résumés and student data out of this shared index. Resolve citations to reviewed source URLs server-side.

## Phase 4 · Adaptation, verification and analytics

```mermaid
erDiagram
  student_profile ||--o{ schedule_block : excludes
  student_profile ||--o{ skill_verification : attempts
  skill ||--o{ skill_verification : assesses
  skill_verification ||--o{ verification_item : contains
```

| Table | Columns and constraints |
|---|---|
| schedule_block | **id**, user_id, kind, start_on, end_on?. Kind is exam or pause. End cannot precede start. Only a pause may be open-ended. |
| skill_verification | **id**, user_id, skill_id, started_at, attempted_at?, score?, assessed_proficiency?. A pending attempt has no submission time or result. |
| verification_item | **verification_id, item_no**, question, expected_answer, submitted_answer?. Never include the answer key in the quiz response. |

Merge overlapping exclusions before scheduling. Move only unfinished tasks and retain prerequisite links. Keep self-assessments separate from verified results. Derive analytics from attempts, interview turns, task completion and activity timestamps.

## Integrity, access and query costs

- **Ownership.** Every user_id points to student_profile except on student_profile itself, request_receipt and auth_session, where it points to app_user. Derive it from the authenticated principal. Scope nested reads and writes through the parent, including chat history, interviews and task updates. A UUID alone grants no access.
- **Deletion.** Cascade deletion from app_user through private records, children and links. Restrict deletion of shared careers, skills and sources while referenced. Retire them instead. Invalidate sessions, evict user caches and purge temporary files. Keep encryption keys outside PostgreSQL and exclude sensitive inputs from logs.
- **Indexes.** PostgreSQL indexes primary and unique keys automatically. Add indexes for referencing columns without a matching leading index. Prioritise `auth_session(user_id, expires_at)`, `recommendation_run(user_id, created_at DESC)`, `roadmap_task(roadmap_id, scheduled_on) WHERE completed_at IS NULL`, `task_prerequisite(roadmap_id, prerequisite_id)`, `learning_activity(roadmap_id, occurred_at)` and owner/time indexes for history lists. Verify plans with realistic data before adding more.
- **Migration tests.** Check duplicate emails, duplicate links, cross-plan dependencies, conflicting active plans, unconsented external reports, deletion cascades and retained shared resources. Add service tests for cycles, concurrent updates and cross-student isolation.
