# 19 · Turn a posting into a preparation plan

Use a real campus posting you are allowed to share, or try the built-in fictional example. The analyser compares skill names against your profile and suggests practice. A match means that you listed the skill. Check the proficiency, qualifications and experience the employer actually expects.

## Try it

1. Open **Job analyser** and choose **Try a sample posting**. Leave Gemini unchecked for local analysis.
2. Choose **Analyse job description**. Read the requirements, qualifications, experience and responsibilities. Verify the labels against the original text.
3. If your profile has missing skills, a preparation checklist appears. Open a resource, try an exercise and check its box. Study days recalculate after the server saves your progress.
4. Refresh, expand the latest entry in **Recent comparisons** and choose **Open preparation plan**. Use **Show older comparisons** for earlier records. Deleting a comparison removes its checklist.

The job checklist and roadmap are independent. Day 1 means the next session you dedicate to this job. It does not reserve calendar dates, change roadmap progress, award proficiency or log study hours.

## Calculate the estimate

Suppose you list Java and have 30 minutes per day. A posting requires Java and SQL, prefers Docker and mentions REST APIs in its duties. The plan starts with the missing required skill.

| Priority | Example | Exercise budget | Study days |
| --- | --- | ---: | --- |
| Required | SQL | 45 min | 1–2 |
| Preferred | Docker | 30 min | 2–3 |
| Confirm relevance | REST APIs | 15 min | 3 |

The total is 90 minutes. Dividing by 30 gives three study days. Once SQL is complete, the remaining 45 minutes need two days. Each estimate is a time box for a single exercise. It cannot measure proficiency. Changing your daily time in Profile & settings changes the pace when you reopen the plan. Reanalyse the posting to compare new skills because the saved gaps reflect your earlier profile.

## Follow the request

| File | Role |
| --- | --- |
| `frontend/src/placement/index.jsx` | Collects the posting and consent. Loads private history in pages of ten. |
| `frontend/src/placement/JobChecklist.jsx` and `frontend/src/placement/job.css` | Display tasks, progress and links. Checkboxes change after successful saves. |
| `backend/src/main/java/in/preptoplaced/placement/PlacementController.java` | Validates input, reads identity from the authenticated session and requests optional Gemini advice. |
| `backend/src/main/java/in/preptoplaced/placement/Comparison.java` | Uses a controlled skill list and phrase matching to separate requirements, preferences and other mentions. |
| `backend/src/main/java/in/preptoplaced/placement/PlacementHistory.java` | Saves gaps and task positions together in a transaction. Reads and updates require the owner account. |
| `backend/src/main/java/in/preptoplaced/placement/JobPlan.java` | Calculates study days from remaining tasks and the current daily budget. |
| `backend/src/main/resources/db/migration/V9__job_preparation.sql` | Links each checklist row to one saved skill. Foreign keys cascade deletion from comparison or account. |

The server saves skill labels, task order, priorities, completion, comparison metadata and consent details. The original posting, extracted sentences and generated advice stay out of the database. With consent, the posting and skill gaps go to Google Gemini for extra advice. Local comparison and checklist generation work without a key.

## Verify the API

Start the app and sign in using Swagger at `http://127.0.0.1:8090/swagger-ui/index.html`. Authorize with your test account's token after onboarding. For a repeatable example, give the test profile Java as its only skill and set its daily time to 30 minutes.

Send `POST /api/v1/placement/job` with this body.

```json
{
  "description": "Java and SQL required, Docker preferred. Responsibilities include building REST APIs.",
  "allowGemini": false
}
```

Expect a 200 response containing the local comparison, `RULE_BASED` and a plan with 90 minutes remaining. Copy the returned `plan.id` into the paths below in place of `{id}`.

| Request | What to check |
| --- | --- |
| `GET /api/v1/placement/history/job?offset=0` | The report ID matches the plan ID and `hasPlan` is true. |
| `PUT /api/v1/placement/job/{id}/plan/1` with `{"completed":true}` | The first task is complete and 45 minutes remain. Repeating the request leaves the same state. |
| `GET /api/v1/placement/job/{id}/plan` | Saved progress returns. Another student's token gets 404. |
| `DELETE /api/v1/placement/history/{id}` | A 204 confirms deletion. Reopening the plan returns 404. |

Run `./mvnw "-Dtest=PlacementTest,ProjectGeneratorTest" test` from `backend/` or use `.\mvnw.cmd` on Windows. Run `npm test -- src/placement/JobChecklist.test.jsx` from `frontend/`.

## Troubleshooting

- **No checklist**. Earlier comparisons and results without recognised gaps have no exercises. Check the posting for named skills and analyse again.
- **Wrong priority**. A keyword parser can miss negation, unfamiliar terminology or complex clauses. Separate required and preferred skills under clear headings, then verify the result.
- **400 response**. Use 20–12,000 characters and at most 300 lines. Task positions start at 1. Set `completed` to true or false.
- **Save interrupted**. Reopen the checklist from history to confirm the saved state before retrying.
