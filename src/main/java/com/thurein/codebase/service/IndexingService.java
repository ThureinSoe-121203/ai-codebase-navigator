package com.thurein.codebase.service;

import com.thurein.codebase.entity.IndexingJob;
import com.thurein.codebase.entity.IndexingStatus;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.entity.RepositoryStatus;
import com.thurein.codebase.exception.ResourceNotFoundException;
import com.thurein.codebase.repository.IndexingJobRepository;
import com.thurein.codebase.repository.RepositoryRepository;
import com.thurein.codebase.worker.IndexingWorker;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Entry point for indexing: creates the job record, flips the repository to
 * INDEXING and hands the heavy work to the background worker, so the HTTP
 * request returns immediately (design sections 3 and 7.4).
 */
@Service
public class IndexingService {

    private final IndexingJobRepository indexingJobRepository;
    private final RepositoryRepository repositoryRepository;
    private final RepositoryService repositoryService;
    private final IndexingWorker indexingWorker;

    public IndexingService(IndexingJobRepository indexingJobRepository,
                           RepositoryRepository repositoryRepository,
                           RepositoryService repositoryService,
                           IndexingWorker indexingWorker) {
        this.indexingJobRepository = indexingJobRepository;
        this.repositoryRepository = repositoryRepository;
        this.repositoryService = repositoryService;
        this.indexingWorker = indexingWorker;
    }

    public IndexingJob startIndexing(Long repositoryId) {
        Repository repository = repositoryService.getRepositoryById(repositoryId);

        // Phase 1 Fix 4: only one indexing job per repository at a time.
        // Reject (409 via GlobalExceptionHandler) instead of queueing, so two
        // workers never delete/write the same repository's chunks concurrently.
        indexingJobRepository.findFirstByRepositoryIdAndStatus(repositoryId, IndexingStatus.RUNNING)
                .ifPresent(running -> {
                    throw new IllegalStateException(
                            "Indexing already in progress for repository " + repositoryId
                                    + " (job " + running.getId() + ")");
                });

        IndexingJob job = new IndexingJob();
        job.setRepository(repository);
        job.setStartedAt(LocalDateTime.now());
        job = indexingJobRepository.save(job);

        repository.setStatus(RepositoryStatus.INDEXING);
        repositoryRepository.save(repository);

        indexingWorker.run(job.getId());
        return job;
    }

    public IndexingJob getJob(Long jobId) {
        return indexingJobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Indexing job not found with id: " + jobId));
    }
}
