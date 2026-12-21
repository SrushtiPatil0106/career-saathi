# 10 · How the career mentor reads your plan

## Try it locally

1. Start the app as described in the README, sign in and finish onboarding. Choose a career and complete a roadmap task.
2. Open the career mentor. Leave the Google consent box clear if shown. Ask “What have I completed?” Compare the answer to the dashboard.
3. Ask “Which skills am I missing?” Compare the answer to the skill gap page. The mentor can still show reading links offline. Opening an external reading needs internet.
4. If you have a Google API key and want to try external generation, set `GEMINI_API_KEY` in the server environment before starting Java. Sign in, enable consent and ask a fresh question, e.g. “What is the next step on my schedule?” Check the reply’s source. Local guidance remains available if the key is absent, a quota is exhausted or the provider response fails validation. Never put a real key in React, a screenshot, a request body or Git.

## Understand the two calls

A language model can ask the application to run a function. Java decides what functions exist and which fields they may return. Consider a student asking “What have I completed?”

1. React sends `POST /api/v1/coach/chat` to Spring Boot. The authenticated principal identifies the student. The server loads only that account’s plan and recent history. It retrieves up to three readings from the public collection.
2. With consent and a configured key, Java sends the question, chosen career, reading titles and excerpts, up to two earlier approved exchanges and four function descriptions to Gemini. Gemini selects one function. No account identifier is needed. Separate optional neural retrieval can send a query with the topic, next skill and career before generation.
3. Suppose Gemini returns `roadmapProgress`. Java checks that it received exactly one recognised name and no arguments. Spring AI invokes the matching method on the current request's data. Java supplies its already calculated completion percentage and up to three completed task titles.
4. The second request adds that one function result. Gemini writes an explanation. The server validates a single JSON string field called `answer`, attaches the curated source links, encrypts the exchange and returns it to React. The server applies a shared limit of ten generation requests per minute and two concurrent generation jobs. Each successful mentor answer uses two generation requests. The separate embedding feature has its own limits.

| Function | Additional data returned |
| --- | --- |
| `studySchedule` | Daily minutes, pause state and next action |
| `roadmapProgress` | Completion percentage and up to three completed task titles |
| `skillGaps` | Self-reported skill levels, skills in progress and missing skills |
| `readingsOnly` | No extra student data |

These methods cannot accept a student ID, query another account, edit tasks or run SQL. The chat form can still contain sensitive text you enter yourself. Use fictional details for demos. A direct follow-up such as “Tell me more” after a private question stays local even if you enable consent for that follow-up.

## Trace the code

| File | What to look for |
| --- | --- |
| `frontend/src/coach/index.jsx` | Consent, question and response display |
| `backend/src/main/java/in/preptoplaced/coach/MentorController.java` | Authenticated context, consent checks, selected readings, reply and fallback |
| `backend/src/main/java/in/preptoplaced/ai/MentorTools.java` | Four read-only Spring AI `@Tool` methods |
| `backend/src/main/java/in/preptoplaced/ai/GuidanceAi.java` | Spring AI prompt and callbacks, Gemini HTTP adapter, limits and validation |
| `backend/src/test/java/in/preptoplaced/ai/GuidanceAiTest.java` | Scripted Gemini responses and rejected tool requests |
| `backend/src/test/java/in/preptoplaced/coach/CoachTest.java` | Local database, private history, consent boundaries and account isolation |

## Verify the API

Open `http://127.0.0.1:8090/swagger-ui/index.html` on your running laptop. Authenticate as an onboarded student with your bearer token. Try `POST /api/v1/coach/chat` with this body.

```json
{"question":"What have I completed?","consent":false}
```

Expect HTTP 201, `source` equal to `RULE_BASED`, `retrieval` equal to `LOCAL` and no tool name. With consent and both external services working, `source` can be `GEMINI` and `retrieval` can be `GEMINI_EMBEDDING`. The two fields describe different steps. A generated answer includes the selected tool name. `GET /api/v1/coach/chat` returns this student's saved conversation.

Run the tests from `backend` with `./mvnw -Dtest=GuidanceAiTest,CoachTest test` or on Windows PowerShell with `.\mvnw.cmd "-Dtest=GuidanceAiTest,CoachTest" test`. These tests simulate Google and use no external API key. A passing test verifies the application protocol, while live provider availability and model access depend on your Google account.
