# Current database relationships

Flyway V1–V10 are the authoritative schema. The optional PostgreSQL vector caches contain only public material and can be rebuilt. Public skills and readings remain when a student deletes their account.

```mermaid
erDiagram
    app_user ||--o{ auth_session : authorises
    app_user ||--o| student_profile : owns
    student_profile }o--|| career_path : selects
    student_profile ||--o{ student_interest : lists
    student_profile ||--o{ student_exam : excludes
    student_profile ||--o{ student_skill : rates
    student_skill }o--|| skill : references
    student_profile ||--o{ preferred_career : prefers
    preferred_career }o--|| career_path : names
    career_path ||--o{ career_interest : matches
    career_path ||--|{ career_skill : describes
    career_skill }o--|| skill : requires
    student_profile ||--o{ career_recommendation : receives
    career_recommendation }o--|| career_path : ranks
    student_profile ||--o{ roadmap : follows
    career_path ||--o{ roadmap : guides
    roadmap ||--o{ roadmap_task : orders
    roadmap_task }o--|| skill : practises
    student_profile ||--o{ learning_activity : logs
    app_user ||--o{ placement_analysis : compares
    placement_analysis ||--o{ placement_skill : records
    placement_skill ||--o| job_preparation : prompts
    app_user ||--o{ project_recommendation : saves
    app_user ||--o{ coach_interview : starts
    coach_interview ||--o{ coach_turn : grades
    app_user ||--|{ coach_session : owns
    coach_session ||--o{ coach_exchange : contains
    app_user ||--o{ skill_verification : attempts
    career_path ||--o{ skill_verification : scopes
    skill_verification ||--|{ verification_item : includes
    verification_item }o--|| quiz_question : uses
    skill ||--o{ quiz_question : tests
    mentor_source {
      string title PK
      string url UK
      string lesson
    }
```

Each `coach_exchange` stores a question and response together. The composite key reference binds the exchange to its session and student. The project brief is a saved snapshot. A job task references a detected skill for a specific analysis. Task session dates are calculated from remaining work and availability, so there is no duplicated row for a task spanning several days.
