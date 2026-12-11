package com.thurein.codebase.service;

import com.thurein.codebase.client.GitHubClient;
import com.thurein.codebase.dto.CreateRepositoryRequest;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.exception.DuplicateResourceException;
import com.thurein.codebase.exception.ResourceNotFoundException;
import com.thurein.codebase.model.GitHubRepositoryResponse;
import com.thurein.codebase.repository.ChatMessageRepository;
import com.thurein.codebase.repository.CodeChunkRepository;
import com.thurein.codebase.repository.CodeFileRepository;
import com.thurein.codebase.repository.ConversationRepository;
import com.thurein.codebase.repository.IndexingJobRepository;
import com.thurein.codebase.repository.RepositoryRepository;
import com.thurein.codebase.util.GitHubUrlParser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RepositoryService {

    private final RepositoryRepository repositoryRepository;
    private final CodeChunkRepository codeChunkRepository;
    private final CodeFileRepository codeFileRepository;
    private final IndexingJobRepository indexingJobRepository;
    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final GitHubClient gitHubClient;
    private final GitHubUrlParser gitHubUrlParser;

    public RepositoryService(RepositoryRepository repositoryRepository,
                             CodeChunkRepository codeChunkRepository,
                             CodeFileRepository codeFileRepository,
                             IndexingJobRepository indexingJobRepository,
                             ConversationRepository conversationRepository,
                             ChatMessageRepository chatMessageRepository,
                             GitHubClient gitHubClient,
                             GitHubUrlParser gitHubUrlParser) {
        this.repositoryRepository = repositoryRepository;
        this.codeChunkRepository = codeChunkRepository;
        this.codeFileRepository = codeFileRepository;
        this.indexingJobRepository = indexingJobRepository;
        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.gitHubClient = gitHubClient;
        this.gitHubUrlParser = gitHubUrlParser;
    }

    public List<Repository> getAllRepositories() {
        return repositoryRepository.findAll();
    }

    public Repository createRepository(CreateRepositoryRequest request) {
        // Parse first: an invalid URL fails before any database or network work.
        GitHubUrlParser.OwnerRepo ownerRepo = gitHubUrlParser.parse(request.githubUrl());

        // Cheap duplicate check before calling GitHub (the DB unique constraint
        // remains as the final safeguard against races).
        if (repositoryRepository.existsByGithubUrl(request.githubUrl())) {
            throw new DuplicateResourceException("Repository with this GitHub URL already exists");
        }

        GitHubRepositoryResponse githubRepository =
                gitHubClient.getRepository(ownerRepo.owner(), ownerRepo.repo());

        Repository repository = new Repository();
        repository.setName(request.name());
        repository.setGithubUrl(request.githubUrl());
        repository.setDefaultBranch(githubRepository.defaultBranch());

        return repositoryRepository.save(repository);
    }

    public Repository getRepositoryById(Long id) {
        return repositoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found with id: " + id));
    }

    @Transactional
    public void deleteRepository(Long id) {
        Repository repository = getRepositoryById(id);
        // Delete children first, in dependency order, so no foreign key is
        // violated; entity cascades remain as a backstop.
        chatMessageRepository.deleteByRepositoryId(id);
        conversationRepository.deleteByRepositoryId(id);
        codeChunkRepository.deleteByRepositoryId(id);
        codeFileRepository.deleteByRepositoryId(id);
        indexingJobRepository.deleteByRepositoryId(id);
        repositoryRepository.delete(repository);
    }
}
