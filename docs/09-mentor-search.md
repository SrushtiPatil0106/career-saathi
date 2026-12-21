# 9 · How the mentor finds a reading

**Goal.** A student asks how to practise SQL joins. We want a short answer based on an actual reading with a link the student can inspect. Retrieval-augmented generation (RAG) means finding that material first and including its text in the generation request.

## Start with a local experiment

1. With an onboarded account open **Career mentor**. Leave external processing off. Ask “How do I practise SQL joins?” Inspect the source links and the search label. The app works without a provider.
2. Try “How do I combine rows from two tables?” Exact words may change the local ranking. This motivates using an embedding, a list of numbers representing meaning. A similar direction between two vectors indicates related content.
3. For external search, use a separate Google developer account and review provider terms and billing. Follow the server key instructions in START-HERE.html. Before starting Java, also set `$env:CAREER_EMBEDDINGS_ENABLED="true"` in PowerShell or `export CAREER_EMBEDDINGS_ENABLED=true` in Bash. For Docker Compose, edit the same setting in your private .env file. Restart the server. Use a fictional question and give permission on that message. Check the label to see which search actually ran.

The signed-in endpoint **GET /api/v1/ai/status** returns four fields. Without a key or vector extension, a typical response is shown below.

```json
{"geminiConfigured":false,"neuralSearch":false,"pgvector":false,"readings":46}
```

Configuration flags do not verify your provider account. Inspect the actual reply for `source` and `retrieval`. A Gemini-generated answer can use local readings. A rule-based answer can use Gemini search if the generation step fails. External requests that already went out may count towards provider limits even when the final answer falls back.

## Trace a request in Java

Under `backend/src/main/java/in/preptoplaced/` open these files in order.

1. `coach/MentorController.java` checks consent and builds the search from the question, current topic and selected path. Private follow-ups stay local.
2. `ai/Library.java` combines title terms, text matches and 16 topic groups with the optional neural score. It returns at most three readings from the union of skills and mentor sources. All links originate in the catalogue. These internal scores only order reading material.
3. `ai/ReadingIndex.java` handles the public index. The first approved search may embed up to 46 public readings in a batch. Later requests reuse them. H2 installations keep the index in memory for this process. With pgvector the cache can survive restarts. Changed passages are refreshed. Only public passages and vectors enter the shared index. The student's query vector is transient.
4. `ai/GeminiEmbeddings.java` implements Spring AI's EmbeddingModel for the Gemini Embedding 2 batch API. Document and query prefixes describe the retrieval task. Java checks the number of outputs, 768 numeric coordinates per item and nonzero finite lengths. Normalising means scaling each vector to length one. The dot product then equals cosine similarity. PostgreSQL can compute the same similarity with `1 - (embedding <=> query)`.
5. `controller/AiStatusController.java` reports server configuration without reading out the key. `frontend/src/coach/index.jsx` uses this to display the per-message consent option.

Search handles one external lookup at a time and at most eight per minute across the process. After a provider failure, a one-minute pause avoids repeat charges or immediate rate-limit retries. Local matching continues. An answer may still use Gemini if generation succeeds.

## Verify and troubleshoot

From `backend`, run `./mvnw -Dtest=ReadingIndexTest test` or `.\\mvnw.cmd -Dtest=ReadingIndexTest test` on Windows. The tests simulate the provider and verify malformed vectors, a rate limit, caching, consent and retrieval with no word overlap. No real key is required.

If local search is always shown, check `GEMINI_API_KEY` and `CAREER_EMBEDDINGS_ENABLED` in the terminal that starts Java, restart it, sign in and approve a fresh question. Check access to [Gemini embeddings](https://ai.google.dev/gemini-api/docs/embeddings). For pgvector use PostgreSQL and enable the extension before application startup. H2 still supports neural retrieval through Java when configured.
