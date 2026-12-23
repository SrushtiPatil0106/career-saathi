# PrepToPlaced

*From preparation to placement.*

**Student edition 0.6.0** · AI-powered career guidance and campus placement preparation

Personal career planning and placement practice for Indian college students. This is a runnable Java and React project with an embedded local database, optional PostgreSQL and optional Google Gemini. No ChatGPT account, cloud workspace, Node installation or API key is needed to run the packaged application.

## Which download do I need?

- For the ready-to-run app, open **Releases** on GitHub and select `preptoplaced.zip`. It contains the launchers, the compiled Java application and the editable source.
- GitHub’s **Code → Download ZIP** and **Source code** downloads contain the source only. Follow **Build from source** below to compile the app.

## Start the complete ZIP

**First time? Open `START-HERE.html`** in the extracted project folder. Pick your operating system. It includes the startup message to look for, commands you can copy, a sample student and fixes for common errors.

**Moving from version 0.2.0, 0.3.0, 0.4.0, 0.4.1 or 0.5.0?** Close both servers. Extract this release into a new folder and copy the entire old `data` folder next to the new JAR before starting it. Keep the original backed up. Keep the local database filename `saathi.mv.db` unchanged. Sign in again after the upgrade. See the upgrade section in START-HERE.html for details.

1. Install Java 21 and check `java -version`. Extract the complete ZIP to a writable folder. Keep the folder for your next session.
2. In that folder double-click `Start-Windows.cmd` on Windows, or run `sh start.sh` on Linux or macOS. You can also run `java -jar preptoplaced.jar` directly. If the JAR is absent you have the source-only edition. Use the build section below.
3. Wait until the terminal says “Started PrepToPlacedApplication”. Open **http://127.0.0.1:8090/**. Keep the terminal running. Choose **Build my plan** and create a local account. No real email or email verification is required for a demo.
4. Try Java at Independent level, SQL at Beginner, Java Backend Developer as preferred, 60 minutes per day and a date next month. Open your top path, dashboard and roadmap. Complete a task, log actual study time separately and reload. On mobile, use the menu in the top left.
5. Stop with Ctrl+C. Restart from the same folder. Sign in again. With no configured JWT_SECRET, restarting invalidates existing sign-ins. Data remains in the local `data` folder. The preview and your own local instance have separate databases.

**Read the current lesson** in [docs/08-running-application.md](docs/08-running-application.md) or open `frontend/public/guide/index.html` offline. It includes a demo route, exact code paths, actual REST contracts and viva questions. The earlier numbered chapters preserve the design and first lesson. They include future ideas and earlier API shapes. For implementation details follow chapters 8–21 and the code. Chapter 9 covers search and embeddings, chapter 10 explains read-only function calls and chapter 11 explores the study analytics. Chapters 12–15 cover interview practice, personalised project briefs, résumé privacy and the Docker deployment options. Chapter 16 explains the deadline checker with an example you can calculate by hand. Chapters 17–21 cover the latest features and a five-minute demonstration.

## New in 0.6.0

- **Career explorer** shows the first prerequisite to practise and estimates study days from the daily time you chose.
- **My roadmap → Log this session** records partial progress on a task that spans days. Dashboard totals include the same minutes. [Daily study lesson](docs/17-daily-plan.md)
- **Skill gaps → Practise missed skills** varies the question and shows results for each topic. The practice bank has 62 questions across 31 required skills. [Quiz lesson](docs/18-skill-practice.md)
- **Job analyser → Try a sample posting** builds a saved preparation checklist with priorities and time estimates. [Job preparation lesson](docs/19-job-plan.md)
- **Career mentor → New chat** keeps discussions separate. Older chats appear in General. **Résumé analyser → Practise this line** opens an editable mock interview draft with fresh permission controls. [Mentor and résumé lesson](docs/20-mentor-sessions.md)

Use the [five-minute demo and implementation map](docs/21-release-map.md) for your evaluation. View the [database relationships](docs/current-schema.md) on GitHub.

## Check a placement deadline

Open **My roadmap → Check deadline** to compare how much practice remains with the time available before a campus drive. Try a new daily budget or a later finish date around exams. Only **Apply schedule** saves the change. See the [deadline checker walkthrough](docs/16-deadline-check.md) for the arithmetic, API examples and tests.

## What works

- Registration, BCrypt passwords, two-hour revocable bearer sessions, logout, profile editing and password-confirmed account deletion.
- Four-step onboarding, ten careers, ranked top three, transparent skill coverage, required and optional skills, and three-question skill checks with feedback and history.
- Daily tasks and weekly/monthly groups, prerequisite order, study resources, project work, revision and deadline warnings. Edit daily time, exam dates or pause under Profile & settings. Completion stays separate for each path.
- Dashboard with a seven-day Recharts chart of logged minutes, progress, next tasks and upcoming milestones. An hour per missing proficiency level is a practice estimate, never a prediction of time to job readiness.
- Study insights for the last 28 days, including active study days, results from recent checks, topics to revisit and interview trends by type.
- PDFBox résumé review, job description comparison, saved project briefs, private mentor with curated links, three-question technical, HR, résumé and project interviews with persistent feedback and history.
- Three project difficulties per career. Practise designing a saved proposal, or describe a project you have actually built. Local interview scenarios rotate across rounds. A 90-second speaking timer never affects your marks.
- A résumé preview lets you remove identifying text before approving any optional Gemini feedback. Check the excerpt yourself because automatic masking can miss details.
- Optional validated Gemini guidance. The app works locally with rule-based results, a question bank and keyword scoring. Keyword matches can miss context and do not certify technical correctness or predict hiring. Review all advice and résumé rewrites yourself.

## Keep your data private

Bind to loopback for personal use. Use fictional details for demonstrations. Never publish the data directory, local credentials, personal PDFs or tokens. The H2 file contains private student information. Protect the computer and use disk encryption. Interview and chat content is encrypted with a local key in `data/history.key`. Back up the entire directory privately with the server stopped. Losing the key makes old transcripts unreadable.

The server processes text PDFs up to 2 MB and five pages. It keeps skill comparison summaries and discards the uploaded file and raw extracted text. A scanned or encrypted PDF needs a new text export. Student-authored chat messages and interview inputs are saved separately. Do not paste sensitive documents into chat. Use the optional consent controls before sharing content with an external provider. Masking is incomplete. No API keys go in frontend files.

This is a student project for local use and evaluation. Before public deployment, add HTTPS, managed secrets and backups, distributed rate limits, email verification and recovery, an isolated PDF worker, security review and production monitoring. The local app uses tab-scoped session storage for access tokens. Protect it against script injection.

## Optional external AI

Set `GEMINI_API_KEY` in your terminal environment before starting Java. Choose an available model with `GEMINI_MODEL` if needed. The default is `gemini-3.5-flash-lite`. The provider account, usage limits and any fees are separate from ChatGPT. The standalone JAR reads environment variables directly. A .env file is only used by Compose.

The Spring AI ChatModel adapter sends evidence to the Gemini API on request. It validates JSON and uses local guidance for absent credentials, rate limits, invalid output and timeouts. The mentor retrieves public material using text matches and small local topic vectors. pgvector can perform cosine similarity on these vectors. With permission on each mentor question, Gemini can choose a single read-only Spring AI function to get scheduling, skill or progress information, or work from readings alone. It cannot update your records. No chat consent is required for local guidance.

Set `CAREER_EMBEDDINGS_ENABLED=true` to add Gemini Embedding 2 to approved searches. This option is off by default. The first such search can embed the whole catalogue and queries incur separate usage. Only public material enters the shared cache. See `docs/09-mentor-search.md` for data handling, cost controls and how to check which search and answer modes were used.

## Build from source

Install a JDK 21, Node 24 LTS (24.15 or later in the 24.x line) and npm. Run from the extracted project root with internet access on the first build.

```sh
cd frontend
npm ci
npm test
npm run build
cd ../backend
./mvnw clean verify
cd ..
java -jar backend/target/preptoplaced-0.6.0.jar
```

Windows PowerShell uses `.\mvnw.cmd clean verify` in the backend folder. The build copies the compiled React client into the executable Spring Boot JAR. If modifying code, launch the freshly built JAR. The root JAR in the complete ZIP is the packaged snapshot. For frontend hot reload run `npm run dev` inside frontend while Java is running and visit http://localhost:5173. Swagger UI is at http://127.0.0.1:8090/swagger-ui/index.html. The public connectivity endpoint is GET /api/v1/health.

The GitHub Actions workflow in `.github/workflows/verify.yml` repeats the build and checks the packaged server when Actions is enabled. No deployment target or API keys are required. Pushing a version tag such as `v0.6.0` that matches the frontend and backend versions also creates a GitHub release. It contains the tested JAR in the complete ZIP, a separate source ZIP and SHA-256 checksums. Ordinary pushes and pull requests only run verification.

Spring Data JPA reads student accounts. Spring JDBC handles session writes, owner-scoped domain queries and transactions. Flyway maintains ten schema migrations. The browser never connects directly to SQL or Gemini.

## PostgreSQL and Docker

On an existing Docker installation, reuse the previous Compose project name to reconnect to your volumes. For a new installation from the complete ZIP, use `docker compose -p preptoplaced-demo -f compose.packaged.yaml up --build` for a self-contained H2 container. The existing Java-only launch still works. See `docs/15-deployment.md` for persistence, configuration, stopping and both PostgreSQL options.

For an existing PostgreSQL 17 database, set DB_URL to a JDBC URL such as `jdbc:postgresql://127.0.0.1:5432/saathi`, DB_USER and DB_PASSWORD. Flyway needs schema creation privileges. For optional pgvector, install the extension and run `CREATE EXTENSION IF NOT EXISTS vector` in that database before setting CAREER_VECTOR_ENABLED=true. Student content does not enter the shared vector index.

Alternatively, copy .env.example to .env, set strong unique DB_PASSWORD and JWT_SECRET values and run `docker compose up --build`. Use at least 32 random bytes for the JWT secret. Compose uses pgvector with PostgreSQL 17, enables the extension when initialising a new volume and persists the database and history key in separate volumes. Stop using `docker compose down` without deleting volumes. Use only one server on port 8090 at a time.

To manage your own history encryption key from the first run, set COACH_HISTORY_KEY to a Base64-encoded 32-byte random key. Keep it stable across restarts. Never commit it to Git.

## Common fixes

- If the server says port 8090 is busy, close the previous instance or use `java -jar preptoplaced.jar --server.port=8091` and open that port.
- If data appears missing, check your working directory and database selection. Do not run two instances against one H2 file.
- If the browser reports an expired session, sign in again. If the PDF cannot be parsed, ensure its text is selectable. If Gemini is unavailable, the app labels its local results.
- For a live walkthrough, use the example job text in chapter 8 and a fictitious résumé. Don't share your own personal history key or any real CV in a presentation.
