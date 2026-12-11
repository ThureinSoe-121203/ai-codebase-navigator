import { useCallback, useEffect, useState } from 'react';
import { ApiError, api } from './api';
import type { Repository } from './types';
import RepositoryList from './components/RepositoryList';
import IndexingPanel from './components/IndexingPanel';
import ChatPanel from './components/ChatPanel';

export default function App() {
  const [repositories, setRepositories] = useState<Repository[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const loadRepositories = useCallback(async () => {
    try {
      const list = await api.listRepositories();
      setRepositories(list);
      setLoadError(null);
      setSelectedId((current) => {
        if (current !== null && list.some((r) => r.id === current)) return current;
        return list.length > 0 ? list[0].id : null;
      });
    } catch (error) {
      setLoadError(
        error instanceof ApiError
          ? error.message
          : 'Could not load repositories.',
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadRepositories();
  }, [loadRepositories]);

  const selected = repositories.find((r) => r.id === selectedId) ?? null;

  function handleCreated(repository: Repository) {
    setRepositories((prev) => [...prev, repository]);
    setSelectedId(repository.id);
  }

  function handleDeleted(id: number) {
    setRepositories((prev) => {
      const next = prev.filter((r) => r.id !== id);
      if (selectedId === id) {
        setSelectedId(next.length > 0 ? next[0].id : null);
      }
      return next;
    });
  }

  return (
    <div className="app">
      <header className="app-header">
        <h1>AI Codebase Navigator</h1>
        <p>
          Register a GitHub repository, index its code, then ask questions and
          get answers grounded in the actual files — with citations.
        </p>
      </header>

      {loadError && (
        <p className="error banner" role="alert">
          {loadError}{' '}
          <button type="button" className="ghost" onClick={() => void loadRepositories()}>
            Retry
          </button>
        </p>
      )}

      <main className="layout">
        <RepositoryList
          repositories={repositories}
          selectedId={selectedId}
          loading={loading}
          onSelect={setSelectedId}
          onCreated={handleCreated}
          onDeleted={handleDeleted}
        />

        <div className="detail">
          {selected ? (
            <>
              <section className="panel">
                <h2>{selected.name}</h2>
                <p className="muted">
                  <a href={selected.githubUrl} target="_blank" rel="noreferrer">
                    {selected.githubUrl}
                  </a>
                </p>
                <p className="muted">
                  Added {new Date(selected.createdAt).toLocaleString()}
                  {selected.defaultBranch && <> · default branch {selected.defaultBranch}</>}
                </p>
              </section>
              <IndexingPanel
                repository={selected}
                onJobFinished={() => void loadRepositories()}
              />
              <ChatPanel repository={selected} />
            </>
          ) : (
            <section className="panel">
              <h2>Getting started</h2>
              <ol className="steps">
                <li>Add a public GitHub repository on the left.</li>
                <li>Start indexing and wait for it to complete.</li>
                <li>Ask questions — answers cite the files and lines they used.</li>
              </ol>
            </section>
          )}
        </div>
      </main>
    </div>
  );
}
