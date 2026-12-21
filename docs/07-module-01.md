# 7 · Module 1 — project setup

## What you will learn

Connect a React component to Spring Boot and verify the connection independently at each end. A successful check proves that a JSON request crossed the browser, Vite and Java. It says nothing about a database or model. Those are deliberately absent from this checkpoint.

The landing page is usable without a student account. It has an original compass mark, light and dark themes, a mobile menu, ten introductory role cards with mini project ideas, a short exercise and FAQs. Its footer checks the API at page load and on request. Only the theme is saved locally. No personal information is collected.

## Step 1 · Check your machine

Extract the entire archive, including `backend/.mvn/`. Open the resulting `preptoplaced/` folder in your IDE. All paths below are relative to that folder. Install a JDK rather than a runtime alone. Check these commands in a terminal.

```sh
java -version
javac -version
node --version
npm --version
git --version
```

Both Java commands should show 21. Use Node 24.15 or newer in the 24.x LTS line with npm. The Maven Wrapper downloads Maven 3.9.12 and checks its SHA-256 on first use. Have a working internet connection, unzip and either curl or wget on Unix. A separate Maven installation is optional.

## Step 2 · Run the Java service

In terminal A on macOS, Linux or Git Bash, run the following.

```sh
cd backend
./mvnw clean verify
java -jar target/preptoplaced-0.4.1.jar
```

For Windows PowerShell use these commands.

```powershell
cd backend
.\mvnw.cmd clean verify
java -jar target/preptoplaced-0.4.1.jar
```

Expect four passing tests, BUILD SUCCESS and then a log saying Spring started on 8090. Leave that terminal running. After editing Java, rebuild and rerun the JAR or use `./mvnw spring-boot:run` for development. Never start both at once on the same port.

## Step 3 · Test the API directly

Open a new terminal. Use `curl.exe` on Windows where PowerShell aliases curl. These calls use the server directly.

```sh
curl -i http://127.0.0.1:8090/api/v1/health
curl -i -X POST http://127.0.0.1:8090/api/v1/health
curl -i http://127.0.0.1:8090/v3/api-docs
```

The GET returns 200 with JSON and a `Cache-Control: no-store` header. Field order does not matter.

```json
{"status":"UP","service":"preptoplaced"}
```

POST must return 405, because this check is read-only. The final call returns the generated OpenAPI schema. Alternatively, visit [local Swagger UI](http://127.0.0.1:8090/swagger-ui/index.html), expand GET /api/v1/health and select **Try it out** then **Execute**. In Postman, choose GET, paste the health URL and leave the body and authentication empty.

## Step 4 · Run React

In terminal B, starting from the project root, run the following.

```sh
cd frontend
npm ci
npm test
npm run build
npm run dev
```

Expect six passing tests, a production bundle in `frontend/dist/` and a development server at [localhost:5173](http://localhost:5173/). Use the terminal URL. Opening the React source HTML as a file skips Vite. In contrast, the bundled guide at `frontend/public/guide/index.html` can be read offline.

To test the production bundle locally, stop the development server and run `npm run preview` from the same folder. Open [localhost:4173](http://localhost:4173/). Keep Java running. Vite is a frontend development and preview tool. All API responses come from Java.

## Step 5 · Trace the request

1. React mounts **ApiStatus**. Its effect creates an AbortController, passes its signal to Axios and displays “Checking API…”. Unmounting cancels the request. In development, Strict Mode may perform an extra setup and cleanup. One cancelled network entry is normal.
2. Axios combines the base path `/api/v1` with `/health`. Vite forwards the resulting same-origin browser request to Java on 8090. This avoids a permissive CORS policy. In production a reverse proxy can route the same path.
3. The package containing **PrepToPlacedApplication** is the root for Spring component scanning. Spring discovers the controller underneath it. The class and method mappings combine to form the final URL. The Java record **HealthResponse** is an immutable DTO. Spring MVC uses Jackson to serialise it to JSON.
4. **ResponseEntity** sets the HTTP status and a no-store header. The React client verifies the status and service fields. This catches a misrouted request that returns an HTML page with HTTP 200. A timeout or malformed response shows an unavailable state with retry.
5. There is no query in this module. A static liveness response needs neither a repository nor a business service. Module 2 will add a separate persistence check through a service, JPA and PostgreSQL. This endpoint will keep its narrow meaning.

## Step 6 · Verify it yourself

- Open the footer. Confirm **API connected**. In browser developer tools, open Network, click the refresh icon and inspect the JSON. Compare it with the direct call by running `curl -i http://localhost:5173/api/v1/health` while Vite is running.
- Stop Java with Ctrl+C in terminal A. In the still-open React page, press the refresh icon. Expect **API unavailable** and **Retry**. The cards should still work. Restart the JAR and retry to see the status recover.
- Choose **View all 10 paths**, open a card with Enter and close it with Escape. Check that the same card regains focus. Try a phone width, open and dismiss the menu, switch themes and reload. Expand each FAQ using the keyboard.
- If you want a small exercise, change the expected service string in the Java unit test only. Run the tests, read the mismatch and restore the expected value. This teaches how a test detects an accidental API change without breaking the application code.

## File-by-file reading order

| Path | Responsibility |
|---|---|
| `README.md`, `.gitattributes`, `.gitignore` | Start commands, line endings and exclusions for secrets and generated output |
| `backend/pom.xml` | Java version, Spring dependency management, tests and executable JAR |
| `backend/mvnw`, `backend/mvnw.cmd`, `backend/.mvn/wrapper/maven-wrapper.properties` | Reproducible Maven launchers and distribution checksum |
| `backend/src/main/resources/application.yml` | Loopback binding, port overrides and standard MVC problem responses |
| `backend/src/main/java/in/preptoplaced/PrepToPlacedApplication.java` | Java entry point and Spring Boot configuration |
| `backend/src/main/java/in/preptoplaced/dto/HealthResponse.java` | Public response fields |
| `backend/src/main/java/in/preptoplaced/controller/HealthController.java` | Health mapping, API documentation and cache policy |
| `backend/src/test/java/in/preptoplaced/HealthControllerTest.java` | Unit test of the controller without starting Spring |
| `backend/src/test/java/in/preptoplaced/HealthHttpTest.java` | Three integration tests with a real server on a random port. Check JSON and headers, POST rejection and OpenAPI registration. |
| `frontend/package.json`, `frontend/package-lock.json` | Scripts, versions and locked package tree |
| `frontend/vite.config.js` | React and Tailwind plugins, development and preview proxy, Vitest settings |
| `frontend/index.html`, `frontend/src/main.jsx` | HTML entry, React root, strict checks, router and styles |
| `frontend/src/App.jsx` | Landing route and unknown-page fallback |
| `frontend/src/pages/Landing.jsx` | Page composition, introductory exercise and FAQs |
| `frontend/src/components/Header.jsx` | Navigation, keyboard dismissal, theme storage and branding |
| `frontend/src/components/CareerPaths.jsx` | Public examples and native dialog for accessible role details |
| `frontend/src/api/health.js` | Axios client, five-second timeout and response checks |
| `frontend/src/components/ApiStatus.jsx` | Request cancellation, feedback and retry |
| `frontend/src/styles.css` | Tailwind import, colour tokens, responsive layout, focus and reduced motion |
| `frontend/public/mark.svg`, `frontend/public/student.png` | Original compass logo and student illustration |
| `frontend/public/guide/index.html` | Offline snapshot of this lesson and diagrams. Edit the Markdown sources for future lessons. |
| `frontend/src/test/setup.js` | DOM matchers and cleanup between tests |
| `frontend/src/test/App.test.jsx` | Four tests for status, recovery, theme persistence and routing |
| `frontend/src/test/health.test.js` | Two client tests for DTO validation and cancellation signal forwarding |

The tests mock the browser's API boundary so the frontend suite can run even if Java is stopped. The separate HTTP tests run the server without a browser. The manual check above verifies that both halves agree.

## Troubleshooting

| Symptom | Next check |
|---|---|
| Wrapper permission denied | In backend run `chmod +x mvnw` on Unix. Verify that the hidden .mvn directory was extracted. |
| Release 21 not supported or compiler missing | Compare `javac -version` with `./mvnw -v`. Point JAVA_HOME to the JDK 21 directory and reopen the terminal. |
| Dependency download fails | Check network access to Maven Central and the npm registry. Configure the approved proxy and trusted CA for each tool when needed. Keep certificate checks on. |
| Java port occupied | Run `java -jar target/preptoplaced-0.4.1.jar --server.port=8091`. In frontend create `.env.local` containing `API_TARGET=http://127.0.0.1:8091` and restart Vite. |
| Vite port occupied | Use `npm run dev -- --port 5174` and open port 5174. |
| API unavailable but the page loads | Check the direct Java URL first, then the same path on Vite. If only Vite fails, check API_TARGET, restart Vite and retry. If both work, inspect the returned service name and status. |
| Node engine or native binding error | Select Node 24 LTS, check your architecture and run `npm ci` inside frontend. Do not copy node_modules across machines. |
| Health works but no student records appear | This is the expected boundary of Module 1. There is no data store, sign-in, student dashboard or Gemini connection yet. |

## Save a checkpoint

After the tests pass, run the following from the extracted project root if you want local Git history. Review the staged files before committing. Git may ask for a local author identity. No remote repository is required.

```sh
git init -b main
git add .gitattributes .gitignore README.md docs backend frontend
git diff --cached --stat
git commit -m "Set up PrepToPlaced web client and Spring health API"
```

**Next lesson** introduces the first versioned database migration and verifies that a skill can be read from PostgreSQL after restarting the application.
