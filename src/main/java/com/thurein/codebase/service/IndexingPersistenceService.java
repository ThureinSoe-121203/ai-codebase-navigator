package com.thurein.codebase.service;

import com.thurein.codebase.entity.CodeChunk;
import com.thurein.codebase.entity.CodeFile;
import com.thurein.codebase.entity.IndexingJob;
import com.thurein.codebase.entity.IndexingStatus;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.entity.RepositoryStatus;
import com.thurein.codebase.repository.CodeChunkRepository;
import com.thurein.codebase.repository.CodeFileRepository;
import com.thurein.codebase.repository.IndexingJobRepository;
import com.thurein.codebase.repository.RepositoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * All database writes of the indexing pipeline, each in its own short
 * transaction (Phase 1 Fixes 1 and 5). This is a separate bean on purpose:
 * @Transactional only works through Spring's proxy, so transactional methods
 * called from inside the same class would silently not start a transaction.
 * The worker does all network work (GitHub, embeddings) first and calls
 * these methods only when data is ready to be written.
 */
@Service
public class IndexingPersistenceService {

    private final IndexingJobRepository indexingJobRepository;
    private final RepositoryRepository repositoryRepository;
    private final CodeFileRepository codeFileRepository;
    private final CodeChunkRepository codeChunkRepository;

    public IndexingPersistenceService(IndexingJobRepository indexingJobRepository,
                                      RepositoryRepository repositoryRepository,
                                      CodeFileRepository codeFileRepository,
                                      CodeChunkRepository codeChunkRepository) {
        this.indexingJobRepository = indexingJobRepository;
        this.repositoryRepository = repositoryRepository;
        this.codeFileRepository = codeFileRepository;
        this.codeChunkRepository = codeChunkRepository;
    }

    /** One fully fetched + chunked + embedded file, staged in memory before the swap. */
    public record StagedFile(String path, String language, String contentHash, int sizeBytes,
                             List<StagedChunk> chunks) {
    }

    /** One chunk with its serialized embedding, staged in memory before the swap. */
    public record StagedChunk(int index, int startLine, int endLine, String text, String embedding) {
    }

    /** Records the resolved commit SHA on the job so pollers can see progress. */
    @Transactional
    public void recordCommitSha(Long jobId, String sha) {
        IndexingJob job = indexingJobRepository.findById(jobId).orElseThrow();
        job.setCommitSha(sha);
        indexingJobRepository.save(job);
    }

    /**
     * Phase 1 Fix 1: replaces the repository's index atomically. Old chunks and
     * files are deleted only here — after every network step has already
     * succeeded — so a failed re-index can never destroy a working index.
     */
    @Transactional
    public void swapIndex(Long jobId, Long repositoryId, String sha, List<StagedFile> stagedFiles) {
        Repository repository = repositoryRepository.findById(repositoryId).orElseThrow();

        codeChunkRepository.deleteByRepositoryId(repositoryId);
        codeFileRepository.deleteByRepositoryId(repositoryId);

        int chunksCreated = 0;
        for (StagedFile staged : stagedFiles) {
            CodeFile codeFile = new CodeFile();
            codeFile.setRepository(repository);
            codeFile.setCommitSha(sha);
            codeFile.setPath(staged.path());
            codeFile.setLanguage(staged.language());
            codeFile.setContentHash(staged.contentHash());
            codeFile.setSizeBytes(staged.sizeBytes());
            codeFile = codeFileRepository.save(codeFile);

            for (StagedChunk stagedChunk : staged.chunks()) {
                CodeChunk chunk = new CodeChunk();
                chunk.setCodeFile(codeFile);
                chunk.setRepository(repository);
                chunk.setChunkIndex(stagedChunk.index());
                chunk.setStartLine(stagedChunk.startLine());
                chunk.setEndLine(stagedChunk.endLine());
                chunk.setContent(stagedChunk.text());
                chunk.setEmbedding(stagedChunk.embedding());
                codeChunkRepository.save(chunk);
                chunksCreated++;
            }
        }

        repository.setLastCommitSha(sha);
        repository.setStatus(RepositoryStatus.READY);
        repositoryRepository.save(repository);

        IndexingJob job = indexingJobRepository.findById(jobId).orElseThrow();
        job.setStatus(IndexingStatus.COMPLETED);
        job.setFilesIndexed(stagedFiles.size());
        job.setChunksCreated(chunksCreated);
        job.setFinishedAt(LocalDateTime.now());
        indexingJobRepository.save(job);
    }

    /** Completes a job without touching the index (idempotent same-SHA skip). */
    @Transactional
    public void markCompleted(Long jobId, Long repositoryId, int filesIndexed, int chunksCreated) {
        IndexingJob job = indexingJobRepository.findById(jobId).orElseThrow();
        job.setStatus(IndexingStatus.COMPLETED);
        job.setFilesIndexed(filesIndexed);
        job.setChunksCreated(chunksCreated);
        job.setFinishedAt(LocalDateTime.now());
        indexingJobRepository.save(job);

        Repository repository = repositoryRepository.findById(repositoryId).orElseThrow();
        repository.setStatus(RepositoryStatus.READY);
        repositoryRepository.save(repository);
    }

    /**
     * Records a failure in its own transaction so it persists even when the
     * main flow threw. The repository returns to READY when a previous index
     * exists (lastCommitSha set) — the old index is still intact thanks to
     * Fix 1 — and is FAILED only when no index ever succeeded.
     */
    @Transactional
    public void markFailed(Long jobId, Long repositoryId, String errorMessage) {
        IndexingJob job = indexingJobRepository.findById(jobId).orElseThrow();
        job.setStatus(IndexingStatus.FAILED);
        job.setErrorMessage(errorMessage);
        job.setFinishedAt(LocalDateTime.now());
        indexingJobRepository.save(job);

        Repository repository = repositoryRepository.findById(repositoryId).orElseThrow();
        repository.setStatus(repository.getLastCommitSha() != null
                ? RepositoryStatus.READY
                : RepositoryStatus.FAILED);
        repositoryRepository.save(repository);
    }
}
