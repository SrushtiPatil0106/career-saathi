# 5 · REST API design

**Only `GET /api/v1/health` runs in Module 1.** It is public and returns HTTP 200 with this JSON when Spring can serve the request.

```json
{"status":"UP","service":"preptoplaced"}
```

This proves the web server is reachable. It makes no database or Gemini call. The remaining contracts are a plan for subsequent modules. Each path below starts with `/api/v1`.

## How to read the contracts

- Send JSON unless a row specifies a file. Use camelCase DTO fields, UUIDs for IDs, ISO dates for study days and UTC timestamps for events. Interpret “today” in the profile time zone, initially `Asia/Kolkata`.
- Read collections with `?limit=20&cursor=…` and return `{items, nextCursor}`. Return a `Location` header for a new resource. A 204 response has no body.
- After login, send `Authorization: Bearer <access-token>`. Except for the public health check and the authentication rules below, all routes require a valid access token and live session. Validate signature, issuer, audience, expiry and session ID (`sid`). Keep short-lived access tokens in React memory.
- Resolve student identity from the token subject. Scope every private query to the owner, including nested IDs, mentor memory, AI tools and citations. Return 404 for missing and other students’ private records alike. Never accept a client-supplied owner ID. Use TLS and `Cache-Control: no-store` for private data.

## Phase 1 · Identity and onboarding

The browser first requests a CSRF token. For **all** authentication POSTs, include the matching CSRF cookie and `X-CSRF-TOKEN` header, and check the request origin. Fetch a fresh token after an authentication change. Store the opaque refresh token only in a `Secure`, `HttpOnly`, `SameSite=Strict` cookie scoped to `/api/v1/auth`. Keep its hash in `auth_session`. Rotate on refresh and revoke the session on detected reuse.

| Method and path | Input or access | Success |
|---|---|---|
| `GET /auth/csrf` | Public bootstrap | 200 token and cookie |
| `POST /auth/register` | Public, email and password | 201 account summary |
| `POST /auth/login` | Public, email and password | 200 access token, expiry and refresh cookie |
| `POST /auth/refresh` | Refresh cookie | 200 new access token, expiry and rotated cookie |
| `POST /auth/logout` | Refresh cookie, including when access token expired | 204 revoke session and expire cookie, safe to repeat |
| `GET /me` | Current account | 200 email and onboarding state |
| `DELETE /me` | Require recent reauthentication | 204 revoke all sessions and erase private records and stored files |
| `GET /skills` | Optional `q` search | 200 skill IDs, labels and proficiency scale |
| `GET /me/profile` | Current student | 200 profile or initial empty draft |
| `PATCH /me/profile` | Changed fields and draft step | 200 saved profile and current version |
| `POST /me/profile/complete` | Validate all required fields | 200 completed profile or 400 field errors |

The profile accepts `fullName`, `degree`, `branch`, `academicYear`, `skills: [{skillId, proficiency}]`, `interests`, `preferredCareerIds`, `dailyMinutes`, `careerGoals`, `targetDate`, `timeZone` and `onboardingStep`. Omitted fields stay unchanged. Supplied arrays replace the previous selection. Convert hours to minutes once at the UI boundary.

## Phase 1 · Careers, planning and progress

| Method and path | Input | Success |
|---|---|---|
| `GET /careers` and `GET /careers/{careerId}` | Optional list search or one ID | 200 catalogue or career details, requirements and prerequisites |
| `POST /recommendations` | Completed profile, optional explanation request | 201 ranked run with three careers, or 200 cached run for unchanged inputs |
| `GET /recommendations/{runId}` | Saved run | 200 ranked results, input version and explanation source |
| `PUT /me/selected-career` | `careerId` | 200 selected path, without deleting past roadmaps |
| `GET /careers/{careerId}/skill-gap` | Compare against profile | 200 learned, in-progress, missing and additional skills, with coverage counts |
| `POST /roadmaps` | Selected career, profile availability and target by default | 201 plan, feasibility, total minutes, version and milestones |
| `GET /roadmaps` and `GET /roadmaps/{id}` | Optional `state` filter on list | 200 summaries or month/week/day tasks, resources, prerequisites and completion |
| `PUT /roadmaps/{id}/tasks/{taskId}/completion` | `completed` boolean and roadmap version | 200 updated progress, version and next eligible task |
| `POST /learning-activities` | `roadmapId`, `taskId`, `occurredAt`, actual `minutes` and an idempotency key | 201 saved study session |
| `GET /dashboard` | Current student and local date | 200 greeting, career, coverage, progress, today’s tasks, weekly activity, pending skills, next action and milestones |

Each recommendation combines the career description, required and missing skills, met and required counts, estimated minutes, reasons and priorities. Java computes coverage from required skills that meet the target proficiency. Show no percentage if the denominator is zero. AI can explain the result without changing numbers or ranking. Return empty arrays and a setup action for a new dashboard.

### Example · A checkbox that survives a retry

Use real IDs from the roadmap response. The request below is a future contract.

```http
PUT /api/v1/roadmaps/{id}/tasks/{taskId}/completion HTTP/1.1
Authorization: Bearer <access-token>
Content-Type: application/json

{"completed":true,"version":4}
```

Send the **desired state** on every click. In one transaction, load the owned roadmap and task. If the task already has that state, return current progress without creating another event. Otherwise check the roadmap version and prerequisites, update the task, increment the version and calculate the next action. Return 409 if the plan changed, prerequisites are incomplete or undoing would invalidate completed dependants. React should reload the plan on conflict. Checking a box never creates fictitious study minutes.

## Phase 2 · Placement tools

| Method and path | Input | Success |
|---|---|---|
| `POST /resume-analyses` | Multipart PDF `file`, `allowGemini`, `noticeVersion` | 201 skill gaps, section and grammar issues, evidence-based rewrites and source |
| `POST /job-analyses` | `description` text | 201 mandatory and preferred skills, qualifications, experience, responsibilities, gaps and preparation plan |
| `POST /project-recommendations` | Optional interest and difficulty | 201 ideas with problem, features, stack, difficulty, database and milestones |
| `PUT /project-recommendations/{id}/saved` | `saved` boolean | 200 new saved state |

For each of the three collections, plan `GET /{collection}`, `GET /{collection}/{id}` and `DELETE /{collection}/{id}` for history (200), detail (200) and deletion (204). Filter projects with `?saved=true`.

Validate size, file signature and actual PDF parsing with bounded PDFBox processing. Reject encrypted or unreadable PDFs with 422. Treat uploaded and pasted content as untrusted data, never as instructions. **Default to local processing.** Before sending any resume text to Gemini, disclose provider, content and purpose. Require a specific opt-in and current notice version, and record provider, version, purpose and consent time. Declining leaves local rules available. Keep the encrypted report and discard the raw upload and extracted text. Require fresh consent before sharing resume-derived content for interviews.

## Phase 3 · Private mentoring and interviews

| Method and path | Input | Success |
|---|---|---|
| `POST /chat-sessions` | Empty body | 201 private session |
| `GET /chat-sessions` and `GET /chat-sessions/{id}/messages` | Cursor | 200 session summaries or messages |
| `POST /chat-sessions/{id}/messages` | `text` | 201 student message and reply with verified source references when available |
| `DELETE /chat-sessions/{id}` | Owned session | 204 erase messages and derived memory |
| `POST /interviews` | `type` (technical, HR, resume or project), relevant owned analysis/project ID and consent when needed | 201 session and first question |
| `POST /interviews/{id}/answers` | Current `turnNo` and `answer` | 201 rubric feedback, improved answer, weak topics and one next question or final summary |
| `GET /interviews` and `GET /interviews/{id}` | Cursor or ID | 200 performance history or transcript and scores |
| `DELETE /interviews/{id}` | Owned interview | 204 erase interview and answers |

Retrieve mentor citations only from curated indexed documents. Keep private chat content separate from the shared vector index. Do not return a future question before an answer arrives. Reject an out-of-order answer with 409.

## Phase 4 · Adjustments and evidence

| Method and path | Input | Success |
|---|---|---|
| `GET /me/schedule` | Current student | 200 availability, deadline, exams and pauses |
| `PUT /me/schedule` | `dailyMinutes`, `targetDate`, `blocks: [{kind,startOn,endOn}]` and plan version | 200 revised remaining tasks, earliest finish and reason for any shortfall |
| `POST /skill-checks` | `skillId` | 201 attempt and prompts without solutions |
| `PUT /skill-checks/{id}/answers` | Answers keyed by prompt | 200 score, evidence and assessed proficiency |
| `GET /analytics` | `from` and `to` dates | 200 activity, verification and interview trends based on recorded events |

Keep one source of truth for available minutes. Schedule and profile changes must share the same rescheduling service. Leave completed tasks intact and respect dependencies. Keep self-reported and verified skill levels distinguishable.

## Failure and retry rules for future modules

Use Spring `ProblemDetail` with `application/problem+json`. A validation error can include field-specific messages.

```json
{"type":"about:blank","title":"Bad Request","status":400,
 "detail":"Check the highlighted fields.","errors":{"dailyMinutes":"Enter a positive number of minutes."}}
```

- Use 400 for invalid fields, 401 for invalid credentials or sessions, 403 for failed CSRF checks, 404 for absent private records, 409 for conflicting updates, 413 for oversized uploads, 415 for unsupported media and 422 for unusable content. Never return stack traces, passwords, tokens or raw personal content in errors or logs.
- Rate-limit login by account and IP, and AI operations by student and provider budget. Return 429 with `Retry-After` when the application limit is reached. Do not automatically replay a submission on a timeout without the same `Idempotency-Key`. Scope keys by student and operation, and reject reuse with a different payload.
- Validate generated JSON against the DTO and business rules. For provider outages, invalid output or exhausted provider limits, return a useful local result labelled `source: "RULE_BASED"` and show its limitations. Use `source: "GEMINI"` only for validated provider output. If no meaningful fallback exists, return 503 with a retry hint. Never invent a score, citation or job opening.
