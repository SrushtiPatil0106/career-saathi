# 4 · Dependencies and compatibility

Install a **JDK 21** with `javac`, Git and **Node 24 LTS** (24.15 or later in the 24.x line, with npm). Node runs JavaScript build and test tools only. All application APIs and generative AI code belong in Java. You need an internet connection for first-time downloads. Module 1 needs no database, Docker daemon, passwords or Google account.

## Included now

| File | Dependency | Purpose |
|---|---|---|
| `backend/.mvn/wrapper/maven-wrapper.properties` | Apache Maven 3.9.12, wrapper 3.3.4 | Reproducible build with a distribution checksum |
| `backend/pom.xml` | Spring Boot parent 4.2.1, starter-webmvc, starter-validation, Boot plugin | HTTP controllers, JSON, Jakarta Bean Validation, runnable JAR |
| Same | springdoc-openapi-starter-webmvc-ui 3.3.0 | Generate an OpenAPI description and interactive Swagger UI |
| Same | spring-boot-starter-webmvc-test | Boot's aligned JUnit Jupiter, Mockito and MVC test support |
| `frontend/package.json` | React and React DOM 19.3.1, React Router DOM 7.18.8 | Rendering and navigation |
| Same | Axios 1.22.0, Lucide React 1.94.0, Plus Jakarta Sans Variable 5.3.1 | HTTP, icons and locally served typography |
| Same | Vite 8.4.4, plugin-react 6.3.1, Tailwind CSS and its Vite plugin 4.3.5 | Development server and production build |
| Same | Vitest 5.1.2, jsdom 31.3.0, Testing Library React 16.3.3, jest-dom 8.0.0 and user-event 14.6.15 | Component and interaction tests |

The Maven parent manages matching versions of Spring libraries. Keep the Java release at 21. The npm lockfile pins transitive packages. Use `npm ci` to reproduce the tested tree. Upgrade deliberately and run both test suites after changes.

## Add when used

| Module | Planned dependencies | Why then |
|---|---|---|
| Database | Docker Compose, PostgreSQL 17 with pgvector 0.8.x, starter-data-jpa (Hibernate), PostgreSQL JDBC, starter-flyway, flyway-database-postgresql, Testcontainers for PostgreSQL | Run migrations and integration tests against the actual database. Pin an available image digest when introducing Compose. |
| Authentication | Spring Boot Security and OAuth2 Resource Server starters, JOSE JWT support, Spring Security test | BCrypt, access token signing and validation, filter and access tests |
| Recommendations | Spring AI BOM 2.1.1, spring-ai-starter-model-google-genai | Java integration for Gemini explanations and structured responses |
| Gaps and dashboard | Recharts 3.11.3 and matching React Is peer | Accessible charts backed by real measurements |
| Résumé analysis | Apache PDFBox 3.0.8 or a newer patched 3.x release after security review | Bounded local extraction from untrusted PDFs |
| Mentor | Spring AI Google GenAI embedding starter and pgvector store starter under the same BOM | Semantic retrieval, memory and citations |
| Release | Docker, GitHub Actions and browser automation | Reproducible builds and cross-device checks |

Future versions are candidates to recheck at each module. For example, the Spring AI 2.1.1 Google GenAI starter declares Spring Boot 4.2.1. We'll test the selected model, embedding dimension and database extension together before indexing documents. No API key belongs in a `VITE_*` variable. Vite exposes those values to browsers.

## References

- [Spring Boot system requirements](https://docs.spring.io/spring-boot/system-requirements.html) and [Maven Wrapper](https://maven.apache.org/wrapper/)
- [Spring AI Google GenAI](https://docs.spring.io/spring-ai/reference/api/chat/google-genai-chat.html) and [published starter POM](https://repo.maven.apache.org/maven2/org/springframework/ai/spring-ai-starter-model-google-genai/2.1.1/spring-ai-starter-model-google-genai-2.1.1.pom)
- [Springdoc compatibility](https://springdoc.org/#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot)
- [Vite guide](https://vite.dev/guide/), [Tailwind Vite plugin](https://tailwindcss.com/docs/installation/using-vite) and [pgvector](https://github.com/pgvector/pgvector)
