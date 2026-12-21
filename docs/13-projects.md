# 13 · From project idea to interview practice

## Build a portfolio plan

1. Finish onboarding and choose **Java Backend Developer**. Open **Projects**. The local catalogue has 30 distinct project briefs, three for each supported career. For this role you should see a library fine calculator, a lab booking API and a placement notification queue.
2. Expand **Project brief** on the lab booking card. Read the two features and storage suggestion. A useful test is to try booking the same slot twice at once. Both requests may read the slot as available. A database uniqueness constraint can enforce one successful reservation.
3. Click **Save**, refresh, and open **Saved projects**. Saved briefs are snapshots. Original saved ideas survive version upgrades and changing your selected career. Click **Saved** to remove a bookmark. Removing a generated idea permanently deletes that saved draft.
4. Choose **Practise interview** for a saved idea matching your current career. Check the text before starting the interview. Use a proposal to discuss a hypothetical design. Only claim contributions, testing or results that you can demonstrate.
5. To get a new idea, expand **Generate another idea with Gemini**. Choose a difficulty, read the consent text and use **Generate and save**. A validated proposal opens in Saved projects. Without a key, sufficient quota or a valid response, the page highlights the corresponding rule-based suggestion. You can choose to save that idea manually.

## How personalisation works

Each role and difficulty selects a realistic technology stack, problem, test case and storage approach. Java chooses a skill already rated at least Working where available, then identifies a least-practised skill from the stack. The first milestone respects the daily time budget up to one hour. A recognised interest adds a final exercise, such as drawing the data flow for Networking or automating a repeatable check for Automation. These choices are deterministic and available locally.

Gemini is optional. Generating a new proposal shares the chosen role, stack, difficulty, daily minutes, catalogue skill levels, recognised interest labels and the titles of the three local suggestions. The request excludes the student's name, account ID, email, goals, saved history and uploaded files. The separate **Ask Gemini for tips** button sends the selected local project brief for implementation advice. External requests depend on your configured Google account and its usage limits.

The server validates the structure and lengths of generated fields before saving. It rejects repeated actions within a list, duplicate local titles, unexpected fields and malformed JSON. The role, difficulty, technology stack, focus and identifier come from Java. Model validation cannot prove that a proposed design is technically sound. Review the idea with a teacher before investing significant time.

## Trace the files

| File | Purpose |
| --- | --- |
| `frontend/src/placement/index.jsx` | Project cards, save and remove actions, consent, generated proposal and interview handoff |
| `frontend/src/pages/Workspace.jsx` | Passes the project title and proposed problem to mock interview practice |
| `backend/src/main/java/in/preptoplaced/placement/ProjectBrief.java` | Catalogue, difficulty and personalised milestones |
| `backend/src/main/java/in/preptoplaced/placement/ProjectGenerator.java` | Builds limited model context and validates the response |
| `backend/src/main/java/in/preptoplaced/placement/PlacementController.java` | Loads the signed-in student's plan and stores only their own project briefs |
| `backend/src/main/resources/db/migration/V3__placement.sql` | Composite primary key for owner and project, with account deletion cascading to saved projects |

## API practice and testing

Sign in, finish onboarding and use your bearer token in Swagger. All successful examples below return HTTP 200.

| Request | Body or result |
| --- | --- |
| GET /api/v1/placement/projects | Three local ideas and the signed-in student's saved projects |
| PUT /api/v1/placement/projects/{id} | `{"saved":true}` saves a local suggestion by its server-provided ID. Use `{"saved":false}` to remove one. |
| POST /api/v1/placement/projects/generate | `{"difficulty":"Intermediate","allowGemini":false}` returns a local suggestion without a provider request. |
| POST /api/v1/placement/projects/{id}/advice | Optional tips for a current local suggestion |

A generation response has `source`, `project` and `saved` fields. With permission, a configured key and a validated answer, the source is `GEMINI` and this request creates a saved record. A fallback returns `RULE_BASED` with `saved:false`, meaning no new record was created. Any existing bookmarks are unchanged. Reopening the page does not call Gemini again.

From `backend`, run `./mvnw -Dtest=ProjectGeneratorTest,PlacementTest test` or `.\mvnw.cmd "-Dtest=ProjectGeneratorTest,PlacementTest" test` on Windows. From `frontend`, run `npm test -- src/placement/Projects.test.jsx`. The automated tests simulate model responses. If a saved project has no interview button, check that its career matches your selected path. If a project ID gives HTTP 404, reload the current suggestions before saving.
