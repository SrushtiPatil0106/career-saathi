# 16 · Can I finish before placements?

A campus drive has been announced. You have an exam coming up and can study for an hour each day. Can you finish the remaining roadmap by the drive? The deadline checker lets you compare a different daily budget with a later finish date before changing the saved schedule.

## Try it in the app

1. In **Profile & settings**, mark tomorrow as an exam day and save. Choose a path that still has tasks.
2. Open **My roadmap → Check deadline**. Enter 15 minutes per day, choose a target a few days away and select **Preview schedule**.
3. Compare **Work remaining** with **Time available**. If your target is too close, try the suggested daily budget or the estimated finish date. Each suggestion runs a fresh preview.
4. Close the panel and refresh the page. The saved dates should be unchanged.
5. Preview a different budget and select **Apply schedule**. Refresh again. The new budget and target should persist. Completed tasks, logged time and exam dates should be unchanged.

A paused roadmap shows what would happen if you resumed today. Applying a change keeps it paused. Choose **Resume** when ready. The estimate describes the practice tasks on this roadmap. It cannot predict job readiness or hiring.

## Check the arithmetic by hand

Suppose the remaining tasks add up to **120 minutes**. You have four calendar days including today and the target date, with exams on the two middle days. You already logged 30 minutes today.

| Proposed daily time | Remaining today | Final study day | Total available | Result |
| --- | ---: | ---: | ---: | --- |
| 60 minutes | 30 | 60 | 90 | 30 minutes short |
| 75 minutes | 45 | 75 | 120 | Fits exactly |

Today contributes the larger of zero and the daily budget minus today's logged time. An exam day contributes zero. Tomorrow's budget is independent of how much you studied today. Recording time consumes capacity. Checking off a task reduces the estimated work remaining. Count completed work separately to avoid subtracting the same effort twice.

Java searches for the smallest whole-minute setting between 15 and 720 that fits. More daily time can never reduce total capacity, so binary search needs at most ten comparisons. If no allowed setting works, the checker suggests a later date. All dates use Indian Standard Time.

## Follow the request through the code

| File | Purpose |
| --- | --- |
| `frontend/src/planner/Roadmap.jsx` | Opens the panel and applies the saved server response. |
| `frontend/src/planner/DeadlineCheck.jsx` | Sends trial inputs, cancels stale requests and displays the comparison. |
| `backend/src/main/java/in/preptoplaced/planner/PlanController.java` | Reads the authenticated student's identity and validates the request. |
| `backend/src/main/java/in/preptoplaced/planner/ScheduleChange.java` | Defines the editable fields and the permitted daily time range. |
| `backend/src/main/java/in/preptoplaced/planner/SchedulePreview.java` | Defines the numbers and dates returned to React. |
| `backend/src/main/java/in/preptoplaced/planner/PlanService.java` | Reads the student's profile, exams, activity and unfinished tasks. The separate save operation locks the account row before updating the budget and target. |
| `backend/src/main/java/in/preptoplaced/planner/StudyCalendar.java` | Calculates the capacity, minimum daily budget and dates. |
| `backend/src/main/java/in/preptoplaced/planner/Roadmap.java` | Uses the same calendar to assign dates in prerequisite order. |

Preview is read-only. Applying a change updates the two timing fields on `student_profile` and recalculates `roadmap_task.scheduled_on` for the selected role. The server reads current progress again when applying. No schema change or Gemini call is involved.

## Test the API

Run the app and open `http://127.0.0.1:8090/swagger-ui/index.html`. Use a test account with a completed profile. Use the JWT from the login response under **Authorize**. Never post tokens in chat or screenshots. Use this request body for both operations, replacing the date with a current or future date.

```json
{"dailyMinutes":75,"targetDate":"2030-05-20"}
```

| Operation | Expected result |
| --- | --- |
| `POST /api/v1/plan/preview` | 200 with available and remaining minutes, projected finish, shortfall and the smallest feasible daily setting. |
| `GET /api/v1/plan` | After preview, the saved daily time and target remain unchanged. |
| `PUT /api/v1/plan/schedule` | 200 with the refreshed roadmap and saved timing. |
| `GET /api/v1/plan` | After applying, the saved values match the request. |

A 400 response means the inputs need attention. Use 15–720 whole minutes and a date from today onwards. A 401 means you need to sign in again. A 409 means the account still needs a profile. If the button is absent, check whether any tasks remain. If the estimate changes, look for a new study log, updated exam dates, completed tasks or a new day in India.

## Run the tests

In `backend/`, use `./mvnw "-Dtest=StudyCalendarTest,PlanServiceTest,AuthHttpTest" test`. On Windows use `.\mvnw.cmd` in place of `./mvnw`. In `frontend/`, run `npm test -- src/planner/DeadlineCheck.test.jsx`. See the README for prerequisites.

The calendar tests compare the calculation with a separate day-by-day simulation across 300 repeatable cases. The integration tests also check student isolation, authentication, invalid inputs and whether preview writes any dates. The React tests check that a stale response cannot replace a newer edit.
