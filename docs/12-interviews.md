# 12 · Practise a personalised interview

## A five-minute experiment

1. Sign in, choose **Java Backend Developer** and open **Mock interview**. Select **Technical**, leave external processing off and start the round.
2. A fresh account gets a question about two students reserving the final seat. Open **View scoring rubric**. Try explaining how a conditional update inside a transaction stops two reservations. Use the optional 90-second timer to practise speaking. The timer never submits an answer or changes points.
3. Submit your answer. Compare the highlighted signals with the example. Each answer earns one point per rubric row that matches a keyword or phrase, up to four. Each completed round has up to twelve points. A plausible keyword can appear in an incorrect answer. Explain your reasoning and check technical claims separately.
4. Start another technical round. A fresh sequence for this career moves from transactions to pagination to input validation. The first question changes by career, the second uses a related failure and the third asks about testing a current skill. Reopen the first round from history and confirm that it kept its original question.
5. Try a project idea. Mark it as a proposal to practise how you **would** approach it. This mode uses future plans, possible failures and proposed evidence. Use the regular project mode for your own completed work. For résumé practice, enter one real bullet and remove names, contact information and confidential data.

## How it works

Java counts retained rounds for the signed-in student, selected career and interview type. The remainder after division by three selects one of three local variants. All ten careers have their own technical scenarios. HR, résumé and project practice also rotate. Deleted rounds no longer count, so removing one can cause a scenario to recur. Opening a saved round simply reads the encrypted questions.

The advanced variant asks for deeper justification when the current focus skill is at least level 2 or required skill coverage is at least 60%. This rule sets practice difficulty. It does not estimate a student's chance of employment.

Question generation and answer feedback have **separate consent**. When Google Gemini is configured and you approve question generation, the server makes one request for all three prompts. It sends the practice level, career, mode, next skill, base questions and rubric names. A project description or résumé excerpt is part of its base prompt only in the corresponding mode. The question request excludes prior answers and account identifiers. Each feedback request needs its own permission and can include the displayed question, role, sample answer and submitted response.

Gemini returns one JSON answer field containing three lines. Java checks each topic, order, length, punctuation, duplicates and shared wording with its base prompt. It screens for links and sensitive requests and restricts proposal phrasing. Invalid batches, unavailable credentials, provider errors and rate limits fall back to the local bank. These checks cannot guarantee a generated question is relevant. The original rubric and example stay fixed even if the wording changes. Only the current question appears before submission.

## Read the source

| Path | Responsibility |
| --- | --- |
| `frontend/src/coach/index.jsx` | Round selection, consent, current question, feedback and history |
| `frontend/src/coach/PracticeTimer.jsx` | Browser-only countdown |
| `backend/src/main/java/in/preptoplaced/coach/InterviewController.java` | Owner-scoped reads, request validation, persistence and grading |
| `backend/src/main/java/in/preptoplaced/coach/Practice.java` | Local questions, examples, difficulty and scoring rules |
| `backend/src/main/java/in/preptoplaced/coach/TechnicalTopics.java` | Additional scenarios for all ten careers |
| `backend/src/main/java/in/preptoplaced/coach/InterviewQuestions.java` | Bounded Gemini request and validation |
| `backend/src/main/resources/db/migration/V4__coach.sql` | Interviews and their ordered answer rows |

## Verify the API

After onboarding, use Swagger with a bearer token. Send **POST /api/v1/coach/interviews** with the following request.

```json
{"mode":"Project","detail":"Proposed project: A timetable checker","consent":false}
```

Expect HTTP 201, `questionSource` equal to `RULE_BASED`, and a first question. The prefix `Proposed project:` indicates a proposal only in Project mode. Use `Technical`, `HR`, `Résumé` or `Project` as the mode. Technical and HR ignore the detail field. An omitted consent field defaults to false.

Copy `session.id` into **POST /api/v1/coach/interviews/{id}/answers**.

```json
{"turnNo":1,"answer":"The goal is to flag clashes. I would use a sorted list because adjacent slots are easy to compare.","consent":false}
```

Expect HTTP 200 and the next question. Replaying the same turn returns 409. Reopen the interview with **GET /api/v1/coach/interviews/{id}** before submitting again. With successful external generation, `questionSource` is `GEMINI`. Each answer has its own feedback source. Old encrypted rounds load as local questions.

Run `./mvnw -Dtest=CoachTest,InterviewQuestionsTest test` from `backend` or `.\mvnw.cmd "-Dtest=CoachTest,InterviewQuestionsTest" test` in Windows PowerShell. Tests use a simulated provider and a disposable database.
