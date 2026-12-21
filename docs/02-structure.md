# 2 · Complete project structure

One repository holds both apps. This is the **target** layout across four phases. The Module 1 walkthrough lists every file that ships today. Future directories appear when the corresponding module needs them. Paths are relative to the extracted `preptoplaced/` folder.

```text
preptoplaced/
├── README.md
├── .gitignore
├── .gitattributes
├── .env.example                    # Names and placeholders only, from Module 2
├── compose.yaml                    # Local PostgreSQL with pgvector, from Module 2
├── .github/workflows/verify.yml
├── docs/
│   ├── 01-architecture.md
│   ├── 02-structure.md
│   ├── 03-data-model.md
│   ├── 04-dependencies.md
│   ├── 05-rest-api.md
│   ├── 06-development-plan.md
│   └── 07-module-01.md
├── backend/
│   ├── pom.xml
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/in/preptoplaced/
│       │   │   ├── PrepToPlacedApplication.java
│       │   │   ├── controller/       # HTTP endpoints, including HealthController
│       │   │   ├── service/          # Use cases, matching, scheduling and transactions
│       │   │   ├── repository/       # Owner-scoped JPA queries
│       │   │   ├── entity/           # Database mappings
│       │   │   ├── dto/              # Request and response records
│       │   │   ├── mapper/           # Entities to DTOs
│       │   │   ├── config/           # Framework configuration
│       │   │   ├── security/         # Access tokens, sessions and CSRF
│       │   │   ├── exception/        # Domain errors and controller advice
│       │   │   ├── ai/
│       │   │   │   ├── generation/   # Structured output and fallback
│       │   │   │   ├── retrieval/    # Ingestion, embeddings and citations
│       │   │   │   ├── memory/       # Private conversation history
│       │   │   │   └── tools/        # Authorised functions
│       │   │   └── util/             # Shared pure helpers
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── db/migration/
│       │       ├── prompts/
│       │       └── knowledge/
│       └── test/
│           ├── java/in/preptoplaced/ # Mirrors main packages + integration tests
│           └── resources/
├── frontend/
│   ├── package.json
│   ├── package-lock.json
│   ├── vite.config.js
│   ├── index.html
│   ├── Dockerfile
│   ├── public/
│   │   ├── mark.svg
│   │   └── student.png
│   └── src/
│       ├── main.jsx
│       ├── App.jsx
│       ├── styles.css
│       ├── api/                      # Axios client and domain requests
│       ├── components/               # Shared accessible controls, charts and feedback
│       ├── layouts/                  # Public and signed-in navigation
│       ├── features/                 # Feature forms, state and hooks
│       ├── pages/                    # Page components in route table below
│       └── test/                     # Browser component tests and setup
└── deployment/
    ├── nginx.conf                    # Static assets, SPA fallback and /api proxy
    └── compose.prod.yaml
```

Within a layer, group related classes into feature packages as the application grows. A request should be easy to trace from a React event to the API, Java use case and repository. For example the future roadmap checkbox goes through the roadmap API client, RoadmapController, RoadmapService and an owner-scoped task repository.

## Page map

| Screen | Browser URL | Phase |
|---|---|---|
| Landing | `/` | 1 · available |
| Login and registration | `/login`, `/register` | 1 |
| Student onboarding | `/onboarding` | 1 |
| Dashboard | `/dashboard` | 1 |
| Career explorer | `/careers` | 1 |
| Skill gap analysis | `/careers/:careerId/gaps` | 1 |
| My learning roadmap | `/roadmap` | 1 and 4 |
| Résumé analyser | `/resume` | 2 |
| Job description analyser | `/jobs/analyse` | 2 |
| Project recommendations | `/projects` | 2 |
| Mock interview | `/interviews` | 3 |
| AI career mentor | `/mentor` | 3 |
| Profile and settings | `/settings` | 1 and 4 |

Only the landing page is active in Module 1. Its public role descriptions are reading material. Personalised results will be separate and protected. Unknown pages offer a link home. Future route guards improve navigation while the server independently checks authorisation.
