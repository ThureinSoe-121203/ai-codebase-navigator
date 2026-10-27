package com.thurein.codebase.service;

import com.thurein.codebase.dto.CreateRepositroyRequest;
import com.thurein.codebase.exception.ResourceNotFoundException;
import com.thurein.codebase.repository.Repository;
import com.thurein.codebase.repository.RepositoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RepositoryService {

    private final RepositoryRepository repositoryRepository;

    public RepositoryService(RepositoryRepository repositoryRepository){
        this.repositoryRepository = repositoryRepository;
    }

    public List<Repository> getAllRepositories(){
        return repositoryRepository.findAll();
    }

    public Repository createRepoitory(CreateRepositroyRequest request){
        Repository repository = new Repository();
        repository.setName(request.name());
        repository.setGithubUrl(request.githubUrl());
        return repositoryRepository.save(repository);
    }

    public Repository getRepositoryById(Long id) {
        return repositoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repositroy not found with id: " + id));
    }
}
