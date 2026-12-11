import { useState, type FormEvent } from 'react';
import { ApiError, api } from '../api';
import type { Repository } from '../types';
import StatusBadge from './StatusBadge';

interface Props {
  repositories: Repository[];
  selectedId: number | null;
  loading: boolean;
  onSelect: (id: number) => void;
  onCreated: (repository: Repository) => void;
  onDeleted: (id: number) => void;
}

export default function RepositoryList({
  repositories,
  selectedId,
  loading,
  onSelect,
  onCreated,
  onDeleted,
}: Props) {
  const [name, setName] = useState('');
  const [githubUrl, setGithubUrl] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string> | null>(null);
  const [deletingId, setDeletingId] = useState<number | null>(null);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setFormError(null);
    setFieldErrors(null);
    setSubmitting(true);
    try {
      const created = await api.createRepository({
        name: name.trim(),
        githubUrl: githubUrl.trim(),
      });
      setName('');
      setGithubUrl('');
      onCreated(created);
    } catch (error) {
      if (error instanceof ApiError) {
        setFormError(error.message);
        setFieldErrors(error.fieldErrors);
      } else {
        setFormError('Something went wrong while adding the repository.');
      }
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(repository: Repository) {
    const confirmed = window.confirm(
      `Delete "${repository.name}" and all of its indexed data?`,
    );
    if (!confirmed) return;
    setDeletingId(repository.id);
    try {
      await api.deleteRepository(repository.id);
      onDeleted(repository.id);
    } catch (error) {
      setFormError(
        error instanceof ApiError ? error.message : 'Delete failed. Please try again.',
      );
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <section className="panel">
      <h2>Repositories</h2>

      <form className="repo-form" onSubmit={handleSubmit}>
        <label>
          Name
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="e.g. Spring Boot"
            required
          />
          {fieldErrors?.name && <span className="field-error">{fieldErrors.name}</span>}
        </label>
        <label>
          GitHub URL
          <input
            value={githubUrl}
            onChange={(e) => setGithubUrl(e.target.value)}
            placeholder="https://github.com/owner/repo"
            required
          />
          {fieldErrors?.githubUrl && (
            <span className="field-error">{fieldErrors.githubUrl}</span>
          )}
        </label>
        {formError && <p className="error" role="alert">{formError}</p>}
        <button type="submit" disabled={submitting}>
          {submitting ? 'Adding…' : 'Add repository'}
        </button>
      </form>

      {loading ? (
        <p className="muted">Loading repositories…</p>
      ) : repositories.length === 0 ? (
        <p className="muted">No repositories yet. Add a public GitHub repository above.</p>
      ) : (
        <ul className="repo-list">
          {repositories.map((repository) => (
            <li
              key={repository.id}
              className={repository.id === selectedId ? 'repo-item selected' : 'repo-item'}
            >
              <button
                type="button"
                className="repo-main"
                onClick={() => onSelect(repository.id)}
              >
                <span className="repo-name">{repository.name}</span>
                <span className="repo-url">{repository.githubUrl}</span>
                <span className="repo-meta">
                  <StatusBadge status={repository.status} />
                  {repository.defaultBranch && (
                    <span className="muted">branch: {repository.defaultBranch}</span>
                  )}
                </span>
              </button>
              <button
                type="button"
                className="danger"
                onClick={() => handleDelete(repository)}
                disabled={deletingId === repository.id}
                aria-label={`Delete ${repository.name}`}
              >
                {deletingId === repository.id ? '…' : 'Delete'}
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
