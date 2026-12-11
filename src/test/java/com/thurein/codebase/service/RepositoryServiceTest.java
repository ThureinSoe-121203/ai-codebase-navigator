package com.thurein.codebase.service;

import com.thurein.codebase.client.GitHubClient;
import com.thurein.codebase.dto.CreateRepositoryRequest;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.exception.DuplicateResourceException;
import com.thurein.codebase.model.GitHubRepositoryResponse;
import com.thurein.codebase.repository.ChatMessageRepository;
import com.thurein.codebase.repository.CodeChunkRepository;
import com.thurein.codebase.repository.CodeFileRepository;
import com.thurein.codebase.repository.ConversationRepository;
import com.thurein.codebase.repository.IndexingJobRepository;
import com.thurein.codebase.repository.RepositoryRepository;
import com.thurein.codebase.util.GitHubUrlParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryServiceTest {

    @Mock
    private RepositoryRepository repositoryRepository;

    @Mock
    private CodeChunkRepository codeChunkRepository;

    @Mock
    private CodeFileRepository codeFileRepository;

    @Mock
    private IndexingJobRepository indexingJobRepository;

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @Mock
    private GitHubClient gitHubClient;

    private RepositoryService repositoryService;

    @BeforeEach
    void setUp() {
        repositoryService = new RepositoryService(
                repositoryRepository, codeChunkRepository, codeFileRepository,
                indexingJobRepository, conversationRepository, chatMessageRepository,
                gitHubClient, new GitHubUrlParser());
    }

    @Test
    void duplicateUrlIsRejectedBeforeCallingGitHub() {
        CreateRepositoryRequest request =
                new CreateRepositoryRequest("Demo", "https://github.com/owner/repo");
        when(repositoryRepository.existsByGithubUrl(request.githubUrl())).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> repositoryService.createRepository(request));
        verify(gitHubClient, never()).getRepository(any(), any());
    }

    @Test
    void createFetchesDefaultBranchAndSaves() {
        CreateRepositoryRequest request =
                new CreateRepositoryRequest("Demo", "https://github.com/owner/repo");
        when(repositoryRepository.existsByGithubUrl(request.githubUrl())).thenReturn(false);
        when(gitHubClient.getRepository("owner", "repo"))
                .thenReturn(new GitHubRepositoryResponse("repo", "desc", "Java", "main", 3));
        when(repositoryRepository.save(any(Repository.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Repository saved = repositoryService.createRepository(request);

        assertEquals("Demo", saved.getName());
        assertEquals("main", saved.getDefaultBranch());
        assertEquals("https://github.com/owner/repo", saved.getGithubUrl());
    }

    @Test
    void invalidUrlFailsFast() {
        CreateRepositoryRequest request =
                new CreateRepositoryRequest("Demo", "https://example.com/owner/repo");
        assertThrows(IllegalArgumentException.class,
                () -> repositoryService.createRepository(request));
        verify(repositoryRepository, never()).save(any());
    }

    @Test
    void deleteRemovesMessagesBeforeConversations() {
        Repository repository = new Repository();
        when(repositoryRepository.findById(1L)).thenReturn(Optional.of(repository));

        repositoryService.deleteRepository(1L);

        InOrder inOrder = inOrder(chatMessageRepository, conversationRepository,
                codeChunkRepository, codeFileRepository, indexingJobRepository,
                repositoryRepository);
        inOrder.verify(chatMessageRepository).deleteByRepositoryId(1L);
        inOrder.verify(conversationRepository).deleteByRepositoryId(1L);
        inOrder.verify(codeChunkRepository).deleteByRepositoryId(1L);
        inOrder.verify(codeFileRepository).deleteByRepositoryId(1L);
        inOrder.verify(indexingJobRepository).deleteByRepositoryId(1L);
        inOrder.verify(repositoryRepository).delete(repository);
    }
}
