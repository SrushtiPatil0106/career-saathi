# 17 · Studying one task over several days

Choose **My roadmap** after onboarding. A 45-minute exercise can fit into three 15-minute days. Each day shows its own share of the task. The dashboard uses the same schedule and shows the projected final session for each upcoming milestone.

## Try a short study session

1. Use a practice account. Choose Java Backend Developer with no Java rating and set the daily budget to 15 minutes. Keep today free and mark tomorrow as an exam.
2. Open **My roadmap**. Find the next task, then open **Log this session**. Enter 10 minutes and press **Log progress**.
3. Refresh. A 45-minute task now has 35 minutes left. Today has room for five more minutes. Tomorrow is skipped. The next two study days each have 15 minutes.
4. Open **Dashboard**. Study activity includes the 10 minutes. **Check deadline** now compares the smaller amount of unfinished work to the smaller amount of available time.
5. **Log & finish task** records the last minutes and checks off the task. Use the checkbox alone if you finished early and want to mark completion without logging time. Reopening restores the last unfinished estimate and keeps all actual time logged.

The dashboard’s **Log time** button records other study, such as a lecture. It uses up time in today’s budget and leaves task estimates unchanged. Avoid recording the same minutes twice. The progress percentage counts finished tasks. Partial practice reduces remaining time.

## Follow the request

| File | Responsibility |
| --- | --- |
| `frontend/src/planner/RecordSession.jsx` | Displays the permitted minutes and makes completion explicit. |
| `frontend/src/planner/Roadmap.jsx` | Posts a session, then refreshes the visible week from the response. |
| `frontend/src/planner/sessions.js` | Shares the dated sessions with `frontend/src/pages/Dashboard.jsx`. |
| `backend/src/main/java/in/preptoplaced/planner/PlanController.java` and `TaskPractice.java` | Read the authenticated identity and validate the date, minutes and expected remaining work. |
| `backend/src/main/java/in/preptoplaced/planner/PlanService.java` | Locks the owner’s account and writes both activity and task progress in one database transaction. |
| `backend/src/main/java/in/preptoplaced/planner/Roadmap.java` | Checks ownership, the next prerequisite, the remaining estimate and the day's available minutes. |
| `backend/src/main/java/in/preptoplaced/planner/StudyCalendar.java` | Allocates each task across study days while skipping exams and accounting for earlier tasks. |
| `backend/src/main/resources/db/migration/V8__task_practice.sql` | Adds `practice_minutes` to `roadmap_task`. Existing rows start at zero. |

A task retains a single ID even when several days are required. The estimate for a partially completed exercise stays fixed while it is still needed. Changing study time, pausing or switching career paths preserves that progress. Raising a skill rating to the required level retires any unfinished exercises for that skill. Their activity remains in the study log.

Week totals count the remaining minutes scheduled Monday through Sunday. If the week crosses a month boundary, each month gets its own minutes. The monthly task counter counts each task once in the month of its final session or completion. It can change after a schedule adjustment.

## Verify the API

Run the app and sign in with a test account. In `http://127.0.0.1:8090/swagger-ui/index.html`, use **Authorize** with the login token. First call `GET /api/v1/plan`. Find the task whose ID equals `nextId`. Read its `remainingMinutes` and first entry in `sessions`.

Call `POST /api/v1/tasks/{id}/practice` with that task ID. For a 45-minute task, the following example logs 10 minutes. Replace the date with today’s date in India, copy the current remaining estimate, and stay within the size of the first session.

```json
{"date":"2030-05-20","minutes":10,"expectedRemaining":45}
```

A successful request returns HTTP 200 and the updated plan. Replaying the same request should return 409 because the remaining estimate changed. Refresh after a 409. Another account’s task returns 404. A missing date or non-positive duration returns 400. If there is no next task, check for a pause, exam, completed roadmap or exhausted budget.

From `backend/`, run `./mvnw "-Dtest=DailySessionsTest,PlanServiceTest" test` or use `.\mvnw.cmd` on Windows. From `frontend/`, run `npm test -- src/planner/Sessions.test.jsx`. These checks cover date boundaries, accounting, ownership, stale submissions, reopening, and the session form.
