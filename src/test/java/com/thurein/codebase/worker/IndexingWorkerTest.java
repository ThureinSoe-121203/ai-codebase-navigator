package com.thurein.codebase.worker;

import com.thurein.codebase.client.GitHubClient;
import com.thurein.codebase.entity.IndexingJob;
import com.thurein.codebase.entity.IndexingStatus;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.entity.RepositoryStatus;
import com.thurein.codebase.model.GitHubTreeResponse;
import com.thurein.codebase.repository.IndexingJobRepository;
import com.thurein.codebase.repository.RepositoryRepository;
import com.thurein.codebase.service.ChunkingService;
import com.thurein.codebase.service.CodeIngestionService;
import com.thurein.codebase.service.EmbeddingService;
import com.thurein.codebase.service.IndexingPersistenceService;
import com.thurein.codebase.util.GitHubUrlParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 1 Fixes 1 and 5: the worker fetches everything first and swaps the
 * index only on success, so a failed re-index never destroys a working index.
 */
@ExtendWith(MockitoExtension.class)
class IndexingWorkerTest {

    @Mock
    private IndexingJobRepository indexingJobRepository;
    @Mock
    private RepositoryRepository repositoryRepository;
    @Mock
    private IndexingPersistenceService persistenceService;
    @Mock
    private GitHubClient gitHubClient;
    @Mock
    private CodeIngestionService ingestionService;
    @Mock
    private ChunkingService chunkingService;
    @Mock
    private EmbeddingService embeddingService;

    private IndexingWorker worker;
    private Repository repository;
    private IndexingJob job;

    @BeforeEach
    void setUp() {
        worker = new IndexingWorker(indexingJobRepository, repositoryRepository, persistenceService,
                gitHubClient, new GitHubUrlParser(), ingestionService, chunkingService, embeddingService);

        repository = new Repository();
        repository.setId(1L);
        repository.setGithubUrl("https://github.com/thurein/demo");
        repository.setDefaultBranch("main");
        repository.setStatus(RepositoryStatus.READY);
        repository.setLastCommitSha("oldsha");

        job = new IndexingJob();
        job.setId(5L);
        job.setRepository(repository);
        job.setStatus(IndexingStatus.RUNNING);

        when(indexingJobRepository.findById(5L)).thenReturn(Optional.of(job));
        when(repositoryRepository.findById(1L)).thenReturn(Optional.of(repository));
    }

    @Test
    void gitHubFailureDuringReindex_neverSwapsAndMarksFailed() {
        when(gitHubClient.getBranchHeadSha("thurein", "demo", "main")).thenReturn("newsha");
        lenient().when(indexingJobRepository.findFirstByRepositoryIdAndCommitShaAndStatus(
                1L, "newsha", IndexingStatus.COMPLETED)).thenReturn(Optional.empty());
        when(gitHubClient.getTree("thurein", "demo", "newsha"))
                .thenThrow(new RuntimeException("GitHub is down"));

        worker.run(5L);

        // The old index is never touched: no swap happened.
        verify(persistenceService, never()).swapIndex(any(), any(), any(), any());
        verify(persistenceService).markFailed(eq(5L), eq(1L), eq("GitHub is down"));
    }

    @Test
    void successfulReindex_swapsStagedSnapshot() {
        when(gitHubClient.getBranchHeadSha("thurein", "demo", "main")).thenReturn("newsha");
        lenient().when(indexingJobRepository.findFirstByRepositoryIdAndCommitShaAndStatus(
                1L, "newsha", IndexingStatus.COMPLETED)).thenReturn(Optional.empty());
        GitHubTreeResponse tree = new GitHubTreeResponse("newsha",
                List.of(new GitHubTreeResponse.TreeEntry("src/Main.java", "blob", 100L)), false);
        when(gitHubClient.getTree("thurein", "demo", "newsha")).thenReturn(tree);
        when(ingestionService.selectFiles(tree)).thenReturn(tree.tree());
        when(gitHubClient.getFileContent("thurein", "demo", "src/Main.java"))
                .thenReturn("public class Main {}");
        when(ingestionService.languageOf("src/Main.java")).thenReturn("Java");
        when(chunkingService.chunk("public class Main {}"))
                .thenReturn(List.of(new ChunkingService.ChunkData(0, 1, 1, "public class Main {}")));
        when(embeddingService.embed("public class Main {}")).thenReturn(new float[]{0.1f});
        when(embeddingService.serialize(any())).thenReturn("0.1");

        worker.run(5L);

        ArgumentCaptor<List<IndexingPersistenceService.StagedFile>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(persistenceService).swapIndex(eq(5L), eq(1L), eq("newsha"), captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("src/Main.java", captor.getValue().get(0).path());
        assertEquals(1, captor.getValue().get(0).chunks().size());
        verify(persistenceService, never()).markFailed(any(), any(), any());
    }

    @Test
    void sameShaAlreadyIndexed_completesWithoutFetchingTree() {
        when(gitHubClient.getBranchHeadSha("thurein", "demo", "main")).thenReturn("oldsha");
        when(indexingJobRepository.findFirstByRepositoryIdAndCommitShaAndStatus(
                1L, "oldsha", IndexingStatus.COMPLETED)).thenReturn(Optional.of(job));

        worker.run(5L);

        verify(persistenceService).markCompleted(5L, 1L, 0, 0);
        verify(gitHubClient, never()).getTree(any(), any(), any());
        verify(persistenceService, never()).swapIndex(any(), any(), any(), any());
    }
}
