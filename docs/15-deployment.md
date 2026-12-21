# 15 · Run a private placement demo

The Java launcher in START-HERE.html is the simplest option. This lesson shows how to run a repeatable demo with Docker Compose or connect the same Java server to PostgreSQL. Each setup has its own storage. Creating a Docker container does not move an existing laptop account.

For an existing installation, use your original Compose project name with <code>-p</code> so Docker locates your volumes. The database and user names stay unchanged for compatibility. The commands below show new installations.

## Option A · One local Docker container

Install Docker with Compose v2. From the **complete ZIP**, open the directory that contains `preptoplaced.jar`. Stop the Java launcher first or change the Docker port. The first build needs internet to get the Java base image.

```sh
docker compose -p preptoplaced-demo -f compose.packaged.yaml up --build -d
docker compose -p preptoplaced-demo -f compose.packaged.yaml logs -f app
```

Wait for “Started PrepToPlacedApplication”. Press Ctrl+C to leave the log view. Visit `http://127.0.0.1:8090/`. Check `http://127.0.0.1:8090/api/v1/health` for UP. Register a fictional user, complete onboarding, mark a task and ask the mentor a question. Stop with the command below.

```sh
docker compose -p preptoplaced-demo -f compose.packaged.yaml down
```

Repeat the first command, then sign in. The named appdata volume stores the H2 database and the history key. Keep the same project name and protect the whole volume. Avoid removing volumes when stopping. Set `APP_PORT=8091` in a local .env file for a different host port.

The packaged build uses `deployment/Dockerfile.packaged`. Its ignore file limits the build context to the JAR. Compose binds to loopback, uses a non-root user with no Linux capabilities, and makes the application filesystem read-only except for the data volume and a temporary directory. This option runs the packaged snapshot. Rebuild from source for code changes.

## Option B · PostgreSQL 17 and pgvector with Compose

Copy `.env.example` to `.env`. Fill in DB_PASSWORD and JWT_SECRET with distinct secrets. A password manager can generate two random 64-character values. Never commit this file. Leave GEMINI_API_KEY blank to use local guidance. The PostgreSQL image needs extra download and disk space. Use the same Compose project name for subsequent starts of the same database.

For the complete ZIP, reuse the JAR with both files in the specified order.

```sh
docker compose -p preptoplaced-pg -f compose.yaml -f compose.packaged.yaml up --build -d
docker compose -p preptoplaced-pg -f compose.yaml -f compose.packaged.yaml logs -f app
docker compose -p preptoplaced-pg -f compose.yaml -f compose.packaged.yaml exec postgres psql -U saathi -d saathi -c "SELECT extversion FROM pg_extension WHERE extname='vector'"
```

To stop both services, use `docker compose -p preptoplaced-pg -f compose.yaml -f compose.packaged.yaml down`. Preserve the separate pgdata and appdata volumes. Back up PostgreSQL and the matching application history key together before upgrades. An existing database volume keeps its original password.

For the source edition with your own changes, use `docker compose -p preptoplaced-pg -f compose.yaml up --build`. This runs npm and Maven inside the multi-stage Dockerfile. The database creates the vector extension on its first initialisation with `deployment/00-vector.sql`. Spring runs the Flyway migrations. After login, inspect GET /api/v1/ai/status for pgvector. Enabling pgvector does not itself send requests to Google.

## Option C · Existing PostgreSQL without Docker

Create a dedicated local database and app login. Ask the database administrator to enable the vector extension in that database. Set the following environment variables in the terminal launching Java. In PowerShell use `$env:DB_USER="saathi"`. In Bash use `export DB_USER=saathi`. Supply passwords privately.

| Setting | Value |
| --- | --- |
| DB_URL | jdbc:postgresql://127.0.0.1:5432/saathi |
| DB_USER | The dedicated login with schema permissions |
| DB_PASSWORD | The corresponding password |
| CAREER_VECTOR_ENABLED | true when the extension is present |

Run the usual Java launcher from the same folder each time. Even when PostgreSQL stores the records, the default encryption key stays in the local data folder.

## Troubleshooting and boundaries

- If the browser cannot connect, check the Java log, port number, and whether another app already owns that port.
- If a Compose service exits, run the matching Compose command with `logs app postgres` for the database setup or `logs app` for the single container. Inspect database permissions and free disk space. Do not share secrets in logs.
- If old messages cannot be read, stop the app and restore its matching key and database backup. Generating a new key will not recover old history.
- These instructions provide a private demo. For public access, plan HTTPS, managed secrets, backups and restores, abuse controls, email verification and recovery, isolated document processing and a security review before hosting student records.
