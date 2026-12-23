# 20 · Separate mentor conversations and résumé practice

Try a private conversation about an upcoming drive. Open **Career mentor → New chat**, enter **Java interview** and select **Create chat**. Ask “Which skills am I missing?” and follow up with “Tell me more”. Switch to General and ask about your next task. Switch back to verify the first conversation has its own messages. Use the bin button to delete only that chat.

## How the Java code protects the history

The React selector in `frontend/src/coach/index.jsx` mounts a fresh form every time you switch. A draft and its optional consent checkbox belong to just that form. Each chat loads its latest 50 exchanges. The server retains earlier messages until you delete the chat or account. Up to 30 named chats can coexist with General.

The Java paths below start at `backend/src/main/java/in/preptoplaced/`.

| File | What to look for |
| --- | --- |
| `security/AccountService.java` | Registers a General conversation in the same transaction as the account. |
| `coach/ConversationController.java` | Validates names, checks a student's own list for duplicates and encrypts the title. |
| `coach/MentorController.java` | Uses the account from Spring Security, verifies ownership before retrieval and loads memory from only the chosen conversation. |
| `coach/PrivateText.java` | Encrypts titles and exchanges using AES-GCM. The history key must stay private and travel with an offline backup. |
| `ai/Library.java` and `ai/ReadingIndex.java` | Retrieve relevant public readings. The shared vector tables contain no student chat history. |
| `ai/GuidanceAi.java` | Accepts at most two earlier approved exchanges from the same conversation. The optional tool reads a limited part of your current plan. |

The active career and roadmap come from your current profile. A new chat separates the discussion while continuing to use this profile. With consent off, the response uses local rules. A follow-up to an unapproved private question stays local even if the next request asks for Gemini.

Flyway script `backend/src/main/resources/db/migration/V10__mentor_sessions.sql` creates a General row per previous account and attaches its existing encrypted messages without changing them. A composite foreign key requires the message and session to have the same owner. Deleting a chat cascades to its messages. Deleting an account removes all of its sessions.

## Test the API with Swagger

Start the app, complete onboarding and use **Authorize** at `http://127.0.0.1:8090/swagger-ui/index.html` with the token from a disposable account. Prefix these routes with `/api/v1/coach/chat`.

| Method and path | Body or result | Expected status |
| --- | --- | --- |
| GET or POST on the base route | Existing General chat. A POST uses the question format below. | 200 or 201 |
| POST `/sessions` | `{"title":"Java interviews"}` returns a new ID | 201 |
| GET `/sessions` | List named chats for the signed-in student | 200 |
| POST `/sessions/{id}` | `{"question":"Which skills am I missing?","consent":false}` | 201 |
| GET `/sessions/{id}` | Recent exchanges in order | 200 |
| DELETE `/sessions/{id}` | Remove this chat and its messages | 204 |
| DELETE on the base route | Clear General while keeping the named chats | 204 |

Try the same ID under a second test account. Expect 404. A duplicate title returns 409. If old messages fail to load after moving the app, stop the server and check that the original history key accompanies the original database. A new key cannot recover the messages.

## From a real résumé line to an interview

1. Create a text PDF with a few lines of fictional work for a demonstration. Use only your actual work for a real interview.
2. Open **Résumé analyser**. Upload your PDF, leave external feedback off and choose **Analyse résumé**.
3. A line beginning with an action verb such as “Implemented” may display **Practise this line**. If no suitable line is found, use **Enter my own line**.
4. Check the draft. Remove private details before starting. The draft remains in the current tab's memory. Beginning the interview stores the questions in encrypted history. An AI-assisted résumé review never grants permission for interview generation or answer feedback.

`placement/ResumeReader.java` extracts text with PDFBox. `placement/ResumePrivacy.java` picks at most four distinct action lines and skips detected identifiers. This is a heuristic and can miss names or split a wrapped line. `placement/PlacementController.java` returns the candidates in `practiceLines` on `POST /api/v1/placement/resume`. Only the comparison summary is saved. React passes one selected line through `frontend/src/placement/index.jsx` and `frontend/src/pages/Workspace.jsx` into the editable interview form. It never puts the résumé in a URL.

Run `./mvnw "-Dtest=CoachTest,ResumePrivacyTest" test` in `backend` or use `.\mvnw.cmd` on Windows. In `frontend`, run `npm test -- src/coach src/placement/Resume.test.jsx`.
