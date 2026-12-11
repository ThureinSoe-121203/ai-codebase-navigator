import type {
  ApiErrorBody,
  AskQuestionRequest,
  ChatAnswer,
  Conversation,
  CreateRepositoryRequest,
  IndexingJob,
  Repository,
} from './types';

// Empty base URL = same origin; in dev the Vite proxy forwards /api to
// http://localhost:8080. Set VITE_API_BASE_URL (see .env.example) to
// call a backend on another origin directly.
const API_BASE: string = import.meta.env.VITE_API_BASE_URL ?? '';

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string> | null;

  constructor(status: number, message: string, fieldErrors: Record<string, string> | null = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
      ...init,
    });
  } catch {
    throw new ApiError(0, 'Could not reach the backend. Is Spring Boot running on http://localhost:8080?');
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  const body: unknown = text ? safeJson(text) : null;

  if (!response.ok) {
    const err = body as Partial<ApiErrorBody> | null;
    throw new ApiError(
      response.status,
      err?.message ?? `Request failed (${response.status})`,
      err?.fieldErrors ?? null,
    );
  }

  return body as T;
}

function safeJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}

export const api = {
  /** GET /api/repositories */
  listRepositories(): Promise<Repository[]> {
    return request<Repository[]>('/api/repositories');
  },

  /** POST /api/repositories (201) */
  createRepository(payload: CreateRepositoryRequest): Promise<Repository> {
    return request<Repository>('/api/repositories', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  /** DELETE /api/repositories/{id} (204) */
  deleteRepository(id: number): Promise<void> {
    return request<void>(`/api/repositories/${id}`, { method: 'DELETE' });
  },

  /** POST /api/repositories/{id}/index (202 + job) */
  startIndexing(repositoryId: number): Promise<IndexingJob> {
    return request<IndexingJob>(`/api/repositories/${repositoryId}/index`, {
      method: 'POST',
    });
  },

  /** GET /api/indexing-jobs/{jobId} */
  getIndexingJob(jobId: number): Promise<IndexingJob> {
    return request<IndexingJob>(`/api/indexing-jobs/${jobId}`);
  },

  /** POST /api/repositories/{id}/questions */
  askQuestion(repositoryId: number, payload: AskQuestionRequest): Promise<ChatAnswer> {
    return request<ChatAnswer>(`/api/repositories/${repositoryId}/questions`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  /** GET /api/conversations/{id} */
  getConversation(id: number): Promise<Conversation> {
    return request<Conversation>(`/api/conversations/${id}`);
  },
};
