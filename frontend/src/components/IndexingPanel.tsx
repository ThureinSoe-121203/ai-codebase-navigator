import { useEffect, useRef, useState } from 'react';
import { ApiError, api } from '../api';
import type { IndexingJob, Repository } from '../types';
import StatusBadge from './StatusBadge';

interface Props {
  repository: Repository;
  /** Called when a job finishes so the repository list can refresh its status. */
  onJobFinished: () => void;
}

const POLL_INTERVAL_MS = 2000;

export default function IndexingPanel({ repository, onJobFinished }: Props) {
  const [job, setJob] = useState<IndexingJob | null>(null);
  const [starting, setStarting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const pollTimer = useRef<number | null>(null);
  const finishedNotified = useRef(false);

  // Stop polling when switching repositories or unmounting.
  useEffect(() => {
    setJob(null);
    setError(null);
    finishedNotified.current = false;
    return () => {
      if (pollTimer.current !== null) window.clearInterval(pollTimer.current);
    };
  }, [repository.id]);

  function stopPolling() {
    if (pollTimer.current !== null) {
      window.clearInterval(pollTimer.current);
      pollTimer.current = null;
    }
  }

  function startPolling(jobId: number) {
    stopPolling();
    pollTimer.current = window.setInterval(async () => {
      try {
        const updated = await api.getIndexingJob(jobId);
        setJob(updated);
        if (updated.status !== 'RUNNING') {
          stopPolling();
          if (!finishedNotified.current) {
            finishedNotified.current = true;
            onJobFinished();
          }
        }
      } catch (pollError) {
        stopPolling();
        setError(
          pollError instanceof ApiError
            ? pollError.message
            : 'Lost track of the indexing job. Please refresh.',
        );
      }
    }, POLL_INTERVAL_MS);
  }

  async function handleStart() {
    setError(null);
    setStarting(true);
    finishedNotified.current = false;
    try {
      const started = await api.startIndexing(repository.id);
      setJob(started);
      if (started.status === 'RUNNING') {
        startPolling(started.id);
      } else {
        finishedNotified.current = true;
        onJobFinished();
      }
    } catch (startError) {
      setError(
        startError instanceof ApiError
          ? startError.message
          : 'Could not start indexing. Please try again.',
      );
    } finally {
      setStarting(false);
    }
  }

  const running = job?.status === 'RUNNING' || repository.status === 'INDEXING';

  return (
    <section className="panel">
      <h2>Indexing</h2>
      <p className="muted">
        Indexing downloads the source files, splits them into chunks, and prepares
        them for search. Re-indexing the same commit is a no-op.
      </p>

      <div className="row">
        <StatusBadge status={repository.status} />
        {repository.lastCommitSha && (
          <span className="muted mono">
            last commit: {repository.lastCommitSha.slice(0, 12)}
          </span>
        )}
      </div>

      <button type="button" onClick={handleStart} disabled={starting || running}>
        {starting ? 'Starting…' : running ? 'Indexing…' : 'Start indexing'}
      </button>

      {error && <p className="error" role="alert">{error}</p>}

      {job && (
        <div className="job-box" aria-live="polite">
          <div className="row">
            <strong>Job #{job.id}</strong>
            <StatusBadge status={job.status} />
          </div>
          <dl className="job-grid">
            <dt>Files indexed</dt>
            <dd>{job.filesIndexed}</dd>
            <dt>Chunks created</dt>
            <dd>{job.chunksCreated}</dd>
            {job.commitSha && (
              <>
                <dt>Commit</dt>
                <dd className="mono">{job.commitSha.slice(0, 12)}</dd>
              </>
            )}
            {job.startedAt && (
              <>
                <dt>Started</dt>
                <dd>{new Date(job.startedAt).toLocaleString()}</dd>
              </>
            )}
            {job.finishedAt && (
              <>
                <dt>Finished</dt>
                <dd>{new Date(job.finishedAt).toLocaleString()}</dd>
              </>
            )}
          </dl>
          {job.status === 'RUNNING' && (
            <p className="muted">Working… this panel refreshes every 2 seconds.</p>
          )}
          {job.status === 'FAILED' && job.errorMessage && (
            <p className="error" role="alert">{job.errorMessage}</p>
          )}
        </div>
      )}
    </section>
  );
}
