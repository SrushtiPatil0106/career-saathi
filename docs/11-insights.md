# 11 · Understand Study insights

## Try it with your own data

Open **Dashboard → Log time**, record 15 minutes and then record 20 more. Open **Study insights** from the sidebar. With no earlier entries, today's total is 35 minutes. Checking off a task changes roadmap progress separately. Finish a skill check in **Skill gaps** and complete a three-question mock interview. Return to Study insights to compare the results. The chart updates whenever you reopen this page.

The app groups logged minutes into four rolling seven-day periods ending today in India. The first period begins no earlier than the day you joined. Select a period to see individual days. Comparisons require two complete periods. Study time spans all paths. Practice results use only your selected career. Changing the path hides earlier scores until you switch back.

## Follow the data

1. React renders `frontend/src/insights/index.jsx`. The Axios client sends **GET /api/v1/insights** with your signed-in session.
2. `backend/src/main/java/in/preptoplaced/controller/InsightsController.java` resolves the student from the authenticated principal. Queries group daily logs and retrieve at most five submitted skill checks and five finished interviews per interview type. It reads marks without decrypting interview answers.
3. Java returns `career`, `weeks`, `checks`, `review` and `interviews` in a single JSON response. The browser displays daily totals, questions missed by topic and results over time. Empty history stays empty. Different questions can affect scores. The rubric checks wording and structure, so a high score cannot establish technical correctness.

## Test it

Try GET /api/v1/insights in Swagger. Expect HTTP 401 without signing in, 409 before completing onboarding, and 200 with your own report after setup. Log study time with POST /api/v1/activity and the JSON body `{"minutes":15}`. Fetch the report again. The latest day should increase by 15. A second account should have its own totals.

From `backend`, run `./mvnw -Dtest=InsightsControllerTest test` or `.\\mvnw.cmd -Dtest=InsightsControllerTest test` on Windows. From `frontend`, run `npm test -- src/insights`. If a score is missing, check the active career and whether all answers were submitted. An incomplete interview is absent from the trend.
