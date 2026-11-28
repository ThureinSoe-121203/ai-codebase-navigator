package com.thurein.codebase.service;

import com.thurein.codebase.client.GitHubClient;
import com.thurein.codebase.client.GitHubRepositoryReponse;
import com.thurein.codebase.dto.CreateRepositroyRequest;
import com.thurein.codebase.exception.ResourceNotFoundException;
import com.thurein.codebase.repository.Repository;
import com.thurein.codebase.repository.RepositoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RepositoryService {

    private final RepositoryRepository repositoryRepository;
    private final GitHubClient gitHubClient;

    public RepositoryService(RepositoryRepository repositoryRepository,
                             GitHubClient gitHubClient){
        this.repositoryRepository = repositoryRepository;
        this.gitHubClient = gitHubClient;
    }

    public List<Repository> getAllRepositories(){
        return repositoryRepository.findAll();
    }

    public Repository createRepoitory(CreateRepositroyRequest request){

        if(repositoryRepository.existsByGithubUrl(request.githubUrl())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Repository with this GitHub URL already exists"
            );
        }

        String[] parts = request.githubUrl()
                .replace("https://github.com/" , "")
                .split("/");

        String owner = parts[0];
        String repo = parts[1];

        GitHubRepositoryReponse githubRepository = gitHubClient.getRepository(owner,repo);

        Repository repository = new Repository();

        repository.setName(request.name());
        repository.setGithubUrl(request.githubUrl());
        repository.setDefaultBranch(githubRepository.defaultBranch());

        return repositoryRepository.save(repository);
    }

    public Repository getRepositoryById(Long id) {
        return repositoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repositroy not found with id: " + id));
    }
}

