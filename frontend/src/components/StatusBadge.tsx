import type { IndexingStatus, RepositoryStatus } from '../types';

type Status = RepositoryStatus | IndexingStatus;

const LABELS: Record<Status, string> = {
  PENDING: 'Pending',
  INDEXING: 'Indexing',
  READY: 'Ready',
  RUNNING: 'Running',
  COMPLETED: 'Completed',
  FAILED: 'Failed',
};

export default function StatusBadge({ status }: { status: Status }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{LABELS[status]}</span>;
}
