// Types mirror the Spring Boot DTOs in
// src/main/java/com/thurein/codebase/dto/ — field names match the JSON exactly.

export type RepositoryStatus = 'PENDING' | 'INDEXING' | 'READY' | 'FAILED';
export type IndexingStatus = 'RUNNING' | 'COMPLETED' | 'FAILED';
export type MessageRole = 'USER' | 'ASSISTANT';

/** RepositoryResponse */
export interface Repository {
  id: number;
  name: string;
  githubUrl: string;
  defaultBranch: string | null;
  status: RepositoryStatus;
  lastCommitSha: string | null;
  createdAt: string;
  updatedAt: string;
}

/** CreateRepositoryRequest */
export interface CreateRepositoryRequest {
  name: string;
  githubUrl: string;
}

/** IndexingJobResponse */
export interface IndexingJob {
  id: number;
  repositoryId: number;
  commitSha: string | null;
  status: IndexingStatus;
  filesIndexed: number;
  chunksCreated: number;
  errorMessage: string | null;
  startedAt: string | null;
  finishedAt: string | null;
}

/** AskQuestionRequest */
export interface AskQuestionRequest {
  question: string;
  conversationId?: number | null;
}

/** ChatAnswerResponse.Citation */
export interface Citation {
  filePath: string;
  startLine: number;
  endLine: number;
  snippet: string;
}

/** ChatAnswerResponse */
export interface ChatAnswer {
  conversationId: number;
  answer: string;
  citations: Citation[];
  insufficientEvidence: boolean;
}

/** ConversationResponse.MessageItem */
export interface ConversationMessage {
  role: MessageRole;
  content: string;
  createdAt: string;
}

/** ConversationResponse */
export interface Conversation {
  id: number;
  repositoryId: number;
  title: string | null;
  messages: ConversationMessage[];
}

/** ErrorResponse — the backend's shared error shape */
export interface ApiErrorBody {
  status: number;
  message: string;
  timestamp?: string;
  fieldErrors?: Record<string, string> | null;
}
