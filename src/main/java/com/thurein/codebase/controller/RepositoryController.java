package com.thurein.codebase.controller;

import com.thurein.codebase.dto.CreateRepositroyRequest;
import com.thurein.codebase.repository.Repository;
import com.thurein.codebase.service.RepositoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/repositories")
public class RepositoryController {

    private final RepositoryService repositoryService;

    public RepositoryController(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    @GetMapping
    public List<Repository> getAllRepositories() {
        return repositoryService.getAllRepositories();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Repository createRepository(@Valid @RequestBody
                                           CreateRepositroyRequest request){
        return repositoryService.createRepoitory(request);
    }

    @GetMapping("/{id}")
    public Repository getRepositoryById(@PathVariable Long id){
        return repositoryService.getRepositoryById(id);
    }

}
