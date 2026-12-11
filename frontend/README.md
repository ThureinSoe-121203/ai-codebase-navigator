# AI Codebase Navigator — Frontend

A React + TypeScript single-page app (built with Vite) for the Spring Boot
backend in the project root. It lets you:

1. **Repositories** — list registered GitHub repositories, add one
   (name + GitHub URL), and delete one.
2. **Indexing** — start background indexing for the selected repository and
   watch the job progress (files indexed, chunks created, commit, errors).
   The panel polls the job every 2 seconds until it completes or fails.
3. **Chat** — ask natural-language questions about the selected repository.
   Answers show their citations (file path, line range, code snippet) and a
   notice when the indexed code does not contain enough evidence. Follow-up
   questions continue the same conversation.

## Run

Prerequisites: Node.js 20+ and the backend running (see the project root
README — MySQL + `./mvnw spring-boot:run`).

```bash
cd frontend
npm install
npm run dev
```

Then open http://localhost:5173.

Production build (type-checks, then bundles into `dist/`):

```bash
npm run build
npm run preview   # optional: serve the production build locally
```

## Backend connection

By default the app calls relative `/api/...` URLs, and the Vite dev server
proxies them to `http://localhost:8080` (see `vite.config.ts`). That means
no CORS setup is needed for local development.

If your backend runs somewhere else, copy `.env.example` to `.env` and set:

```bash
VITE_API_BASE_URL=http://localhost:8080
```

When the frontend calls the backend cross-origin like this, the backend's
`CorsConfig` (`src/main/java/com/thurein/codebase/config/CorsConfig.java`)
allows `http://localhost:5173` on `/api/**`. If you serve the frontend from
a different origin, add that origin there.

## API endpoints used

| Method + path | Used for |
| --- | --- |
| `GET /api/repositories` | Repository list |
| `POST /api/repositories` | Add repository (`{name, githubUrl}`) |
| `DELETE /api/repositories/{id}` | Delete repository |
| `POST /api/repositories/{id}/index` | Start indexing (returns the job) |
| `GET /api/indexing-jobs/{jobId}` | Poll indexing progress |
| `POST /api/repositories/{id}/questions` | Ask a question (`{question, conversationId?}`) |
| `GET /api/conversations/{id}` | Reload conversation history |

TypeScript types in `src/types.ts` mirror the backend DTOs field-for-field
(`RepositoryResponse`, `IndexingJobResponse`, `ChatAnswerResponse`,
`ConversationResponse`, `ErrorResponse`). Errors are surfaced from the
backend's shared error shape, including per-field validation messages.

## Project layout

```
src/
  main.tsx                 App entry point
  App.tsx                  Layout: repository list + selected-repo detail
  api.ts                   Typed API client (all fetch calls live here)
  types.ts                 DTO-mirroring TypeScript types
  index.css                Plain-CSS styling (no UI framework)
  components/
    RepositoryList.tsx     List + add form + delete
    IndexingPanel.tsx      Start indexing + 2s job polling
    ChatPanel.tsx          Q&A with citations and conversation history
    StatusBadge.tsx        Repository/job status pill
```
