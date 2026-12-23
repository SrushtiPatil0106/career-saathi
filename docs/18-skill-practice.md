# 18 · Practise the skills you missed

A student answers a SQL question incorrectly and then gets the next SQL question right. Their latest answer is correct, while their total is one correct answer out of two. The app shows both pieces of evidence. The student's self-rating and career coverage stay unchanged.

## Try it in the browser

1. Sign in, finish onboarding and open **Skill gaps → Skill check**. Expand **Results by skill** to see the required skills for this career. Each skill links to its study guide.
2. Select **Start skill check**, answer three questions and select **Check answers**. Review the reasoning and resources. You can open the review again under **Recent checks**.
3. If your latest answer for any skill was wrong, choose **Practise missed skills**. The next round starts with up to three of those skills, using a different question from the last one for each. Other slots go to untried skills first and then to the least recently practised ones. **Start mixed check** uses that rotation across all required skills.
4. Close an unfinished round and choose **Resume skill check**. The same questions return. Submit all three answers together to save them. Switching paths keeps the results for each career separate.

There are two questions per required skill. Expect repeats after a few rounds. One correct answer is useful feedback, but it cannot certify proficiency. **Study insights** counts mistakes in the last five checks, so a recent mistake can appear there even after a successful retry.

## Follow a request

| File | What it does |
| --- | --- |
| `frontend/src/Quiz.jsx` and `frontend/src/Quiz.css` | Display counts, resource links, retry options and answer reviews. React refreshes the totals from Java after submission. |
| `backend/src/main/java/in/preptoplaced/quiz/QuizController.java` | Gets the student ID from the authenticated principal and validates the three answer indices. |
| `backend/src/main/java/in/preptoplaced/quiz/QuizService.java` | Selects distinct topics, checks for unfinished rounds and grades the answers in a transaction. |
| `backend/src/main/resources/db/migration/V7__skill_practice.sql` | Adds 31 questions and an index for student, career and submission time. Existing questions keep their IDs and answer keys. |

The SQL query filters completed rounds by student and career. A window function, `ROW_NUMBER()`, puts the most recent result first within each skill. Separate counts cover all submitted answers. A left join to the career requirements retains skills that have no results yet. The API uses `latestCorrect: null` for those skills.

## Test in Swagger

Start the app and open `http://127.0.0.1:8090/swagger-ui/index.html`. Sign in using a test account and authorise requests with its JWT. Keep that token private.

| Request | Expected behaviour |
| --- | --- |
| `GET /api/v1/skill-checks/evidence?career=Java%20Backend%20Developer` | Returns six required skills with answer counts, last outcomes and study links. The `unfinished` flag tells React when to offer Resume. |
| `POST /api/v1/skill-checks` with `{"career":"Java Backend Developer","retryMissed":true}` | Starts focused practice. If a round is already open, returns that round instead. Omit the flag for a mixed round. |
| `PUT /api/v1/skill-checks/{id}/answers` with `{"answers":[0,2,1]}` | Uses the returned round ID and zero-based option indices. Returns the score and explanations. Repeat the first GET to confirm the updated counts. |
| `GET /api/v1/skill-checks/{id}` | Reviews a completed round. Another student's ID returns 404. |

Successful calls return 200. A 400 can indicate an unknown career or invalid answers. A 401 requires signing in. A 409 means another submission with different answers was already saved. Open the saved review to inspect it.

Run `./mvnw -Dtest=QuizIntegrationTest test` in `backend` or use `.\mvnw.cmd -Dtest=QuizIntegrationTest test` on Windows. The tests in `backend/src/test/java/in/preptoplaced/quiz/QuizIntegrationTest.java` cover student isolation, grading, rotation and retries. In `frontend`, run `npm test -- src/Quiz.test.jsx` for the browser component tests.
