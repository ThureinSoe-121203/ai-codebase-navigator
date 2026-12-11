# AI Codebase Navigator

A Spring Boot backend that turns a public GitHub repository into a searchable,
explainable knowledge base. Register a repository, index its source code, then
ask natural-language questions and get answers grounded in the actual files —
with citations to file paths and line ranges.

## Live demo

**https://ai-codebase-navigator-ea5o.onrender.com**

Deployed on Render (free tier — the first request after idle time can take
about a minute to wake) with a TiDB Cloud (MySQL-compatible) database. The
demo repository `ThureinSoe-121203/ai-codebase-navigator` is already indexed:
ask it questions about its own code.

## What it does

1. **Register** a GitHub repository (URL validated, duplicates rejected, metadata
   fetched from the GitHub API).
2. **Index** it in the background: the file tree at the current commit is
   discovered, source files are filtered and downloaded, split into overlapping
   chunks with line ranges, and embedded (when an AI provider is configured).
3. **Ask** questions: the most relevant chunks are retrieved with hybrid search
   (semantic embeddings + keyword matching), an LLM answers using only that
   evidence, and the response cites the files and lines it used. Follow-up
   questions continue the same conversation.

## Tech stack

- Java 21, Spring Boot 4.1.2 (Web MVC, Data JPA, Validation)
- MySQL (Hibernate `ddl-auto=update`)
- GitHub REST API via `RestClient`
- OpenAI-compatible AI API (chat + embeddings), configured by environment variable
- JUnit 5 / Mockito / MockMvc tests

## Setup

Prerequisites: Java 21, Maven (or use `./mvnw`), MySQL running locally.

```sql
CREATE DATABASE ai_codebase_navigator;
```

Environment variables (IntelliJ: Run → Edit Configurations → Environment variables):

| Variable | Required | Purpose |
| --- | --- | --- |
| `DB_PASSWORD` | yes | MySQL password (never commit it) |
| `DB_URL` | no | JDBC URL, default `jdbc:mysql://localhost:3306/ai_codebase_navigator` |
| `DB_USERNAME` | no | default `root` |
| `OPENAI_API_KEY` | no | enables embeddings + generated answers |
| `AI_MODEL` | no | chat model, default `gpt-4o-mini` |
| `EMBEDDING_MODEL` | no | default `text-embedding-3-small` |
| `GITHUB_TOKEN` | no | raises GitHub API rate limits |

Without `OPENAI_API_KEY` everything still works: indexing stores chunks without
embeddings, retrieval uses keyword search, and the question endpoint returns the
best-matching code locations instead of a generated explanation.

## Run

```bash
./mvnw spring-boot:run
```

## Frontend

A React + TypeScript web UI lives in [`frontend/`](frontend/README.md):
repository management, indexing progress, and a chat view with citations.

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173 (proxies /api to localhost:8080)
```

The backend's `CorsConfig` allows the Vite dev origin
(`http://localhost:5173`) for direct cross-origin calls. See
`frontend/README.md` for details.

## API

| Method + path | Purpose |
| --- | --- |
| `POST /api/repositories` | Register a GitHub repository (201; 400 invalid, 404 unknown GitHub repo, 409 duplicate) |
| `GET /api/repositories` | List registered repositories |
| `GET /api/repositories/{id}` | Repository details incl. indexing status |
| `DELETE /api/repositories/{id}` | Delete repository and all indexed data |
| `POST /api/repositories/{id}/index` | Start background indexing (202 + job; 409 if already indexing) |
| `GET /api/indexing-jobs/{jobId}` | Indexing progress/result |
| `POST /api/repositories/{id}/questions` | Ask a question (optionally with `conversationId`) |
| `GET /api/conversations/{id}` | Conversation with its messages |

### Example

```bash
curl -X POST localhost:8080/api/repositories -H 'Content-Type: application/json' \
  -d '{"name":"Spring Boot","githubUrl":"https://github.com/spring-projects/spring-boot"}'

curl -X POST localhost:8080/api/repositories/1/index

curl localhost:8080/api/indexing-jobs/1

curl -X POST localhost:8080/api/repositories/1/questions -H 'Content-Type: application/json' \
  -d '{"question":"Where does the application start and how is it configured?"}'
```

Response:

```json
{
  "conversationId": 1,
  "answer": "The application starts in ... [1]",
  "citations": [
    {"filePath": "src/main/java/.../Application.java", "startLine": 8, "endLine": 12, "snippet": "@SpringBootApplication ..."}
  ],
  "insufficientEvidence": false
}
```

## Design notes

- **Indexing is asynchronous and idempotent**: re-indexing the same commit is a
  no-op; a new commit replaces the previous snapshot. Job state and repository
  status (`PENDING → INDEXING → READY / FAILED`) are persisted.
- **Grounding**: the model is instructed to answer only from retrieved evidence,
  cite it, and abstain when evidence is insufficient. Retrieved code is treated
  as data, never as instructions (prompt-injection hygiene).
- **Embeddings** are stored as text in MySQL and similarity is computed in
  memory — at this scale (hundreds of files) no separate vector database is
  needed. `RetrievalService` is the single seam where a vector store would slot in.
- **Errors** share one shape: `{status, message, timestamp, fieldErrors?}`.
- **Secrets** live only in environment variables.

See `explain.txt` for a full walkthrough of the code, the request flows, and the
reasoning behind each part.

## Indexing behavior notes

- **One indexing job per repository at a time.** Starting indexing while a job is already RUNNING returns **409 Conflict** with the running job's ID. This is a deliberate "reject, don't queue" decision: the caller can poll the existing job instead of stacking duplicate work.
- **Re-indexing is failure-safe.** The new snapshot is fetched, chunked and embedded fully before the old index is replaced in a single transaction. If GitHub or the embedding provider fails mid-run, the previous index stays intact and the repository remains READY.
- **Retrieval abstains on weak evidence.** A chunk counts as evidence only with a keyword hit or a normalized semantic score >= 0.60; otherwise the chat answers with `insufficientEvidence: true` instead of guessing.
- **Citations are validated.** The response lists only the sources the answer actually referenced with `[n]` markers.
