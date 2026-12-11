package com.thurein.codebase.worker;

import com.thurein.codebase.client.GitHubClient;
import com.thurein.codebase.entity.IndexingStatus;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.model.GitHubTreeResponse;
import com.thurein.codebase.repository.IndexingJobRepository;
import com.thurein.codebase.repository.RepositoryRepository;
import com.thurein.codebase.service.ChunkingService;
import com.thurein.codebase.service.CodeIngestionService;
import com.thurein.codebase.service.EmbeddingService;
import com.thurein.codebase.service.IndexingPersistenceService;
import com.thurein.codebase.util.GitHubUrlParser;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Runs the indexing pipeline on a background thread (design section 7):
 * resolve commit -> discover tree -> filter files -> fetch content ->
 * chunk -> embed -> persist, tracking progress on the IndexingJob and the
 * repository status (PENDING -> INDEXING -> READY / FAILED).
 *
 * Idempotency: if the repository is already indexed at the same commit SHA,
 * the job completes without redoing the work.
 *
 * Phase 1 Fixes 1 and 5: this worker is deliberately NOT @Transactional.
 * All network work (GitHub, embeddings) happens first, staging results in
 * memory; only then does IndexingPersistenceService swap the index inside
 * one short transaction. A failure before the swap leaves the previous
 * working index untouched, and no DB connection is held across network calls.
 */
@Component
public class IndexingWorker {

    private final IndexingJobRepository indexingJobRepository;
    private final RepositoryRepository repositoryRepository;
    private final IndexingPersistenceService persistenceService;
    private final GitHubClient gitHubClient;
    private final GitHubUrlParser gitHubUrlParser;
    private final CodeIngestionService ingestionService;
    private final ChunkingService chunkingService;
    private final EmbeddingService embeddingService;

    public IndexingWorker(IndexingJobRepository indexingJobRepository,
                          RepositoryRepository repositoryRepository,
                          IndexingPersistenceService persistenceService,
                          GitHubClient gitHubClient,
                          GitHubUrlParser gitHubUrlParser,
                          CodeIngestionService ingestionService,
                          ChunkingService chunkingService,
                          EmbeddingService embeddingService) {
        this.indexingJobRepository = indexingJobRepository;
        this.repositoryRepository = repositoryRepository;
        this.persistenceService = persistenceService;
        this.gitHubClient = gitHubClient;
        this.gitHubUrlParser = gitHubUrlParser;
        this.ingestionService = ingestionService;
        this.chunkingService = chunkingService;
        this.embeddingService = embeddingService;
    }

    @Async
    public void run(Long jobId) {
        Long repositoryId = indexingJobRepository.findById(jobId).orElseThrow()
                .getRepository().getId();
        Repository repository = repositoryRepository.findById(repositoryId).orElseThrow();
        try {
            GitHubUrlParser.OwnerRepo ownerRepo = gitHubUrlParser.parse(repository.getGithubUrl());
            String sha = gitHubClient.getBranchHeadSha(
                    ownerRepo.owner(), ownerRepo.repo(), repository.getDefaultBranch());
            persistenceService.recordCommitSha(jobId, sha);

            boolean alreadyIndexed = sha.equals(repository.getLastCommitSha())
                    && indexingJobRepository.findFirstByRepositoryIdAndCommitShaAndStatus(
                            repositoryId, sha, IndexingStatus.COMPLETED).isPresent();
            if (alreadyIndexed) {
                persistenceService.markCompleted(jobId, repositoryId, 0, 0);
                return;
            }

            GitHubTreeResponse tree = gitHubClient.getTree(ownerRepo.owner(), ownerRepo.repo(), sha);
            if (tree != null && tree.truncated()) {
                throw new IllegalStateException(
                        "Repository is too large: GitHub truncated the file tree");
            }
            List<GitHubTreeResponse.TreeEntry> files = ingestionService.selectFiles(tree);

            // Fetch phase (no transaction): build the whole new snapshot in
            // memory. Nothing is deleted yet, so any failure here is harmless.
            List<IndexingPersistenceService.StagedFile> stagedFiles = new ArrayList<>();
            for (GitHubTreeResponse.TreeEntry entry : files) {
                String content;
                try {
                    content = gitHubClient.getFileContent(ownerRepo.owner(), ownerRepo.repo(), entry.path());
                } catch (RestClientResponseException e) {
                    continue; // A single unreadable file must not fail the whole job.
                }
                if (content == null || content.isBlank()) {
                    continue;
                }
                List<IndexingPersistenceService.StagedChunk> stagedChunks = new ArrayList<>();
                for (ChunkingService.ChunkData data : chunkingService.chunk(content)) {
                    float[] vector = embeddingService.embed(data.text());
                    stagedChunks.add(new IndexingPersistenceService.StagedChunk(
                            data.index(), data.startLine(), data.endLine(), data.text(),
                            embeddingService.serialize(vector)));
                }
                stagedFiles.add(new IndexingPersistenceService.StagedFile(
                        entry.path(),
                        ingestionService.languageOf(entry.path()),
                        sha256(content),
                        content.getBytes(StandardCharsets.UTF_8).length,
                        stagedChunks));
            }
            if (stagedFiles.isEmpty() && !files.isEmpty()) {
                throw new IllegalStateException(
                        "Could not fetch any file content from GitHub for this repository");
            }

            // Swap phase: one short transaction replaces the old index.
            persistenceService.swapIndex(jobId, repositoryId, sha, stagedFiles);
        } catch (Exception e) {
            String message = e.getMessage();
            persistenceService.markFailed(jobId, repositoryId,
                    message == null ? e.getClass().getSimpleName()
                            : message.substring(0, Math.min(message.length(), 1000)));
        }
    }

    private String sha256(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
    }
}
