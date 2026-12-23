# 8 · Learn the running application

Start with the README for launch and build commands. Chapters 1–6 describe the original design and future goals. Chapter 7 records the first development checkpoint. **Use this chapter for the core routes and chapters 16–21 for newer features.** In particular, the running dashboard reads a shared plan, and sign-in uses a two-hour token without a refresh cookie.

## A five-minute demonstration

1. Register a test account. Enter your degree, add Java and SQL with different levels, choose a preferred role and set a daily study budget.
2. Compare the first three paths. Open the skill requirements, count the requirements met and verify the coverage by hand.
3. Choose a path with missing skills. Complete the first available task. Log actual study minutes on the dashboard and reload. Show how the two measurements differ.
4. Under **Profile & settings → Study time**, add an exam on an upcoming study day. Save and reopen the roadmap. Check that the remaining work moves and completed tasks stay complete.
5. Paste a sample job description, save a project, try a skill check and answer one mock interview question. Ask the mentor which topic to practise next and inspect a source. Use invented test data, never a private document during a public demonstration.

## Trace one request

The source paths below use two roots. React files live under `frontend/src/`. Java files live under `backend/src/main/java/in/preptoplaced/`. The database configuration is in `backend/src/main/resources/application.yml`. Flyway applies versioned SQL from `backend/src/main/resources/db/migration/`. The default H2 file makes a local demo possible without PostgreSQL. The same feature code supports PostgreSQL. Follow the README to select it.

Open the browser’s Network panel and check a task. `planner/Roadmap.jsx` calls the update function in `pages/Workspace.jsx`. The Axios interceptor in `api/client.js` attaches the token. Spring Security verifies the session, then `planner/PlanController.java` gets the student ID from the signed principal. `planner/PlanService.java` locks the student's row, loads the owned plan through parameterised SQL and checks prerequisites in `planner/Roadmap.java`. A successful transaction returns a fresh plan. React replaces its shared state and recalculates the display.

**Try it.** Repeat the same request with `completed: true`. The task stays complete. Calling **Log time** twice, however, adds two study sessions. This is why a network retry is safe for the completion request and could double-count activity.

## API practice

Use Postman or a similar HTTP client. Prefix the routes below with `http://127.0.0.1:8090/api/v1` for the default local server. Use JSON bodies and `Content-Type: application/json` except for the PDF upload. Registration and login both return a token. Set `Authorization: Bearer <token>` for every private request. Replace each `{id}` with the appropriate ID returned by the running app. Never paste a real token into a report or screenshot.

### 1 · Account and authentication

Read `pages/Auth.jsx`, `security/AuthController.java`, `security/AccountService.java` and `security/SecurityConfig.java`. BCrypt protects stored passwords. A signed JWT carries identity and a session ID. Checking that session in the database allows logout to revoke access before expiry. The browser stores the token in session storage. Protect the site against script injection and use HTTPS when hosting.

| Request | Body or result | Success |
|---|---|---|
| GET /health | Public web connectivity check | 200 |
| POST /auth/register | `{"email":"student@example.com","password":"change-this-demo-pass"}` | 201 |
| POST /auth/login | Same fields as registration | 200 |
| GET /me | Current email | 200 |
| POST /auth/logout | Revokes the current session | 204 |
| DELETE /me | `{"password":"your-current-password"}` permanently deletes the account and linked records | 204 |

### 2 · Onboarding, recommendations and skill gaps

Read `planner/ProfileForm.jsx`, `planner/CareerViews.jsx`, `planner/Profile.java` and `planner/Curriculum.java`. **GET /plan** returns 200 with the catalogue, ranked careers, profile, selected role, tasks and seven days of activity. A new account has a null profile. **PUT /profile** accepts a complete profile, returns 200 and initially selects the highest-ranked role. Use a future target and exact skill and role names from the catalogue.

```json
{
  "fullName": "Demo Student",
  "degree": "B.Tech",
  "branch": "Computer Engineering",
  "year": 3,
  "skills": {"Java": 3, "SQL": 1},
  "interests": [],
  "preferred": ["Java Backend Developer"],
  "dailyMinutes": 60,
  "goals": "Build a placement portfolio",
  "targetDate": "2030-06-30",
  "exams": [],
  "paused": false
}
```

**PUT /career** with `{"career":"Java Backend Developer"}` returns 200 with the selected path. A required skill counts when its reported level reaches the target. For example, meeting three of five required levels gives 60% coverage. Optional skills never change the fraction. Ranking adds 50 points for a preferred path and 20 per matching interest to the rounded coverage. Ties use alphabetical order. These points have no interpretation as employment probabilities.

**POST /explain** returns 200 with a source label and explanation. Follow `Explain.jsx` into `controller/ExplanationController.java`. The model can suggest an exercise. It cannot change the ordering computed in Java.

### 3 · Adaptive roadmap and dashboard

Read `planner/Roadmap.jsx`, `planner/Roadmap.java` and `pages/Dashboard.jsx`. Each missing proficiency level contributes one estimated hour across a lesson, practice, mini project and revision. The catalogue order supplies a prerequisite chain. The scheduler uses Indian Standard Time, skips exams and subtracts time already logged today. The date displayed is the start of a task. Long tasks can span days. Estimates cover scheduled exercises only.

| Request | Example | Success |
|---|---|---|
| PUT /tasks/{id} | `{"completed":true}` using the plan's nextId | 200 |
| POST /activity | `{"minutes":25}` logs real study time for today | 200 |
| PUT /profile | Resubmit all profile fields with updated dailyMinutes, exams or paused | 200 |

Recharts displays actual logged minutes. Completion counts finished tasks. Both are distinct from self-rated skill coverage. Revisit your profile when your proficiency changes.

### 4 · Skill checks

Read `Quiz.jsx`, `quiz/QuizController.java` and `quiz/QuizService.java`. Start with **POST /skill-checks** and `{"career":"Java Backend Developer"}` for the selected role. Submit three zero-based option indices with **PUT /skill-checks/{id}/answers**, for example `{"answers":[0,2,1]}`. Inspect **GET /skill-checks** and **GET /skill-checks/{id}**. Each successful operation returns 200. The server marks the attempt separately from the student's self-ratings. Use the feedback to choose what to review.

### 5 · Placement preparation

Read `placement/index.jsx`, `placement/PlacementController.java`, `placement/ResumeReader.java`, `placement/Comparison.java` and `placement/ProjectBrief.java`. PDFBox extracts text locally on the server. Matching uses the curated skill vocabulary and can miss synonyms or infer the wrong category. Check the original document before acting on advice. A résumé skill that was not mentioned may still be something you know.

| Request | Example | Success |
|---|---|---|
| POST /placement/resume | Multipart form with file set to a text PDF and allowGemini set to false | 200 |
| POST /placement/job | `{"description":"Required skills include Java and SQL. Git is preferred.","allowGemini":false}` | 200 |
| GET /placement/history/resume or /placement/history/job | Saved comparison summaries | 200 |
| DELETE /placement/history/{id} | Remove the chosen summary | 204 |
| GET /placement/projects | Current ideas and saved briefs | 200 |
| PUT /placement/projects/{id} | `{"saved":true}` or `{"saved":false}` | 200 |
| POST /placement/projects/{id}/advice | Implementation guidance for a current idea | 200 |

POST /placement/projects/generate is documented in chapter 13. Use only unlocked, selectable-text PDFs up to 2 MB, five pages and 40,000 extracted characters. A scan needs text recognition before upload. Leaving external processing off keeps the résumé and posting out of Gemini. To opt in, first review the text through POST /placement/resume/preview. Then send the edited text and target career in a JSON multipart part called review as described in chapter 14. Personal details may remain after masking.

### 6 · Mentor, retrieval and interviews

Read `coach/index.jsx`, `coach/MentorController.java`, `coach/InterviewController.java`, `coach/Practice.java`, `coach/PrivateText.java`, `ai/Library.java` and `ai/GuidanceAi.java`.

The mentor retrieves up to three curated public sources using keywords and a local 16-topic vector. Optional pgvector performs similarity search in PostgreSQL. The vectors come from explicit topic aliases. Private chat text stays outside the shared index. With consent and a configured provider, the mentor can use recent consented exchanges and relevant profile context. Otherwise it gives local guidance. Encrypted conversation and interview content depends on the original history key. See chapters 9 and 10 for optional Gemini embeddings and the read-only tools.

| Request | Example | Success |
|---|---|---|
| POST /coach/chat | `{"question":"How should I practise SQL joins?","consent":false}` | 201 |
| GET /coach/chat or DELETE /coach/chat | Read or clear General. For named chats, see chapter 20 | 200 or 204 |
| POST /coach/interviews | `{"mode":"Technical","detail":""}` | 201 |
| POST /coach/interviews/{id}/answers | `{"turnNo":1,"answer":"I would first reproduce the issue with a small input.","consent":false}` | 200 |
| GET /coach/interviews or GET /coach/interviews/{id} | View history or resume a session | 200 |
| DELETE /coach/interviews/{id} | Remove one session | 204 |

Each session has three questions, shown one at a time. Optional question generation uses consent on the start request. Sharing an answer for feedback is a separate choice. See chapter 12. Other modes are HR, Résumé and Project. Supply a relevant bullet or project description for the last two. Local rules check four signals per answer. Review the example yourself because keyword evidence cannot prove technical correctness. Optional Gemini feedback leaves the score unchanged.

### 7 · Study insights and AI configuration

**GET /insights** returns study activity and scores from the signed-in student's records. Read chapter 11 for a practical experiment. **GET /ai/status** reports the server's configured features without making a provider request. Both routes require authentication.

## Viva questions and common fixes

- **Why use transactions?** A failed change should roll back related writes together. Compare the plan before and after an invalid task update.
- **Why retrieve sources?** Retrieval grounds advice in selected material and supplies inspectable links. The model can still make mistakes.
- **Why can the app run without an AI key?** Java owns matching, scheduling and marking. The Spring AI adapter validates a structured answer and falls back on missing credentials, rate limits, timeout or invalid output. Keep GEMINI_API_KEY on the server only.
- **401 or 409?** Sign in again for an expired session. A conflict may mean duplicate registration, incomplete prerequisites or an already submitted interview turn. Reload the affected record before retrying.
- **400, 422 or 429?** Check required fields and dates, verify the PDF has selectable text, or wait before another request. Inspect the response detail in Network.
- **Missing local data after restart?** Check the working directory and database URL. Keep the original data directory and history key secure. Never commit or share them. Use a fresh synthetic account for demonstrations.
