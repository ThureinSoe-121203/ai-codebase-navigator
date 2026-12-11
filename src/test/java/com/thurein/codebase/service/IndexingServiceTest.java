package com.thurein.codebase.service;

import com.thurein.codebase.entity.IndexingJob;
import com.thurein.codebase.entity.IndexingStatus;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.repository.IndexingJobRepository;
import com.thurein.codebase.repository.RepositoryRepository;
import com.thurein.codebase.worker.IndexingWorker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 1 Fix 4: only one indexing job per repository at a time.
 */
@ExtendWith(MockitoExtension.class)
class IndexingServiceTest {

    @Mock
    private IndexingJobRepository indexingJobRepository;
    @Mock
    private RepositoryRepository repositoryRepository;
    @Mock
    private RepositoryService repositoryService;
    @Mock
    private IndexingWorker indexingWorker;

    @InjectMocks
    private IndexingService indexingService;

    private Repository repository;

    @BeforeEach
    void setUp() {
        repository = new Repository();
        repository.setId(1L);
        when(repositoryService.getRepositoryById(1L)).thenReturn(repository);
    }

    @Test
    void startIndexing_succeedsWhenNoJobRunning() {
        when(indexingJobRepository.findFirstByRepositoryIdAndStatus(1L, IndexingStatus.RUNNING))
                .thenReturn(Optional.empty());
        when(indexingJobRepository.save(any(IndexingJob.class))).thenAnswer(inv -> {
            IndexingJob job = inv.getArgument(0);
            job.setId(10L);
            return job;
        });

        IndexingJob job = indexingService.startIndexing(1L);

        assertEquals(10L, job.getId());
        verify(indexingWorker).run(10L);
    }

    @Test
    void startIndexing_rejectsWhenJobAlreadyRunning() {
        IndexingJob running = new IndexingJob();
        running.setId(7L);
        running.setStatus(IndexingStatus.RUNNING);
        when(indexingJobRepository.findFirstByRepositoryIdAndStatus(1L, IndexingStatus.RUNNING))
                .thenReturn(Optional.of(running));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> indexingService.startIndexing(1L));

        assertEquals(true, ex.getMessage().contains("already in progress"));
        verify(indexingJobRepository, never()).save(any());
        verify(indexingWorker, never()).run(any());
    }

    @Test
    void startIndexing_succeedsAgainAfterPreviousJobCompletes() {
        // First call: a job is RUNNING -> rejected.
        IndexingJob running = new IndexingJob();
        running.setId(7L);
        running.setStatus(IndexingStatus.RUNNING);
        when(indexingJobRepository.findFirstByRepositoryIdAndStatus(1L, IndexingStatus.RUNNING))
                .thenReturn(Optional.of(running))
                .thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> indexingService.startIndexing(1L));

        // Second call: previous job completed (no RUNNING job) -> succeeds.
        when(indexingJobRepository.save(any(IndexingJob.class))).thenAnswer(inv -> {
            IndexingJob job = inv.getArgument(0);
            job.setId(11L);
            return job;
        });
        IndexingJob job = indexingService.startIndexing(1L);
        assertEquals(11L, job.getId());
        verify(indexingWorker).run(11L);
    }
}
