import { useEffect, useRef, useState, type FormEvent } from 'react';
import { ApiError, api } from '../api';
import type { ChatAnswer, Citation, Repository } from '../types';

interface Props {
  repository: Repository;
}

interface DisplayMessage {
  role: 'USER' | 'ASSISTANT';
  content: string;
  citations?: Citation[];
  insufficientEvidence?: boolean;
}

export default function ChatPanel({ repository }: Props) {
  const [messages, setMessages] = useState<DisplayMessage[]>([]);
  const [conversationId, setConversationId] = useState<number | null>(null);
  const [question, setQuestion] = useState('');
  const [asking, setAsking] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const listRef = useRef<HTMLDivElement | null>(null);

  // Reset the chat when switching repositories.
  useEffect(() => {
    setMessages([]);
    setConversationId(null);
    setQuestion('');
    setError(null);
  }, [repository.id]);

  // Keep the newest message in view.
  useEffect(() => {
    listRef.current?.scrollTo({ top: listRef.current.scrollHeight, behavior: 'smooth' });
  }, [messages, asking]);

  async function handleAsk(event: FormEvent) {
    event.preventDefault();
    const trimmed = question.trim();
    if (!trimmed || asking) return;

    setError(null);
    setAsking(true);
    setQuestion('');
    setMessages((prev) => [...prev, { role: 'USER', content: trimmed }]);

    try {
      const answer: ChatAnswer = await api.askQuestion(repository.id, {
        question: trimmed,
        conversationId,
      });
      setConversationId(answer.conversationId);
      setMessages((prev) => [
        ...prev,
        {
          role: 'ASSISTANT',
          content: answer.answer,
          citations: answer.citations,
          insufficientEvidence: answer.insufficientEvidence,
        },
      ]);
    } catch (askError) {
      setError(
        askError instanceof ApiError
          ? askError.message
          : 'The question failed. Please try again.',
      );
    } finally {
      setAsking(false);
    }
  }

  async function handleReloadHistory() {
    if (conversationId === null) return;
    setError(null);
    try {
      const conversation = await api.getConversation(conversationId);
      // Server history has no citations; keep local citations where they exist
      // by only using the server copy when local history is empty.
      if (messages.length === 0) {
        setMessages(
          conversation.messages.map((m) => ({ role: m.role, content: m.content })),
        );
      }
    } catch (reloadError) {
      setError(
        reloadError instanceof ApiError
          ? reloadError.message
          : 'Could not reload the conversation.',
      );
    }
  }

  function handleNewConversation() {
    setMessages([]);
    setConversationId(null);
    setError(null);
  }

  const ready = repository.status === 'READY';

  return (
    <section className="panel chat-panel">
      <div className="row spread">
        <h2>Ask about this codebase</h2>
        {conversationId !== null && (
          <span className="row">
            <button type="button" className="ghost" onClick={handleReloadHistory}>
              Reload history
            </button>
            <button type="button" className="ghost" onClick={handleNewConversation}>
              New conversation
            </button>
          </span>
        )}
      </div>

      {!ready && (
        <p className="muted">
          This repository is not indexed yet (status: {repository.status}). Run
          indexing above first — answers are grounded in the indexed code.
        </p>
      )}

      <div className="chat-list" ref={listRef} aria-live="polite">
        {messages.length === 0 ? (
          <p className="muted">
            Ask something like “Where does the application start?” or “How is
            authentication handled?”
          </p>
        ) : (
          messages.map((message, index) => (
            <article
              key={index}
              className={message.role === 'USER' ? 'msg msg-user' : 'msg msg-assistant'}
            >
              <header>{message.role === 'USER' ? 'You' : 'Navigator'}</header>
              <p>{message.content}</p>
              {message.insufficientEvidence && (
                <p className="insufficient">
                  Not enough evidence in the indexed code to answer fully.
                </p>
              )}
              {message.citations && message.citations.length > 0 && (
                <div className="citations">
                  <h3>Sources</h3>
                  {message.citations.map((citation, cIndex) => (
                    <details key={cIndex} className="citation">
                      <summary className="mono">
                        [{cIndex + 1}] {citation.filePath}:{citation.startLine}–
                        {citation.endLine}
                      </summary>
                      <pre>{citation.snippet}</pre>
                    </details>
                  ))}
                </div>
              )}
            </article>
          ))
        )}
        {asking && <p className="muted">Searching the code and writing an answer…</p>}
      </div>

      {error && <p className="error" role="alert">{error}</p>}

      <form className="chat-form" onSubmit={handleAsk}>
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Ask a question about this repository…"
          disabled={asking}
          aria-label="Your question"
        />
        <button type="submit" disabled={asking || question.trim() === ''}>
          {asking ? 'Asking…' : 'Ask'}
        </button>
      </form>
    </section>
  );
}
