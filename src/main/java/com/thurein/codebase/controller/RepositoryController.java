package com.thurein.codebase.controller;

import com.thurein.codebase.dto.CreateRepositoryRequest;
import com.thurein.codebase.dto.RepositoryResponse;
import com.thurein.codebase.service.RepositoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    public List<RepositoryResponse> getAllRepositories() {
        return repositoryService.getAllRepositories().stream()
                .map(RepositoryResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepositoryResponse createRepository(@Valid @RequestBody CreateRepositoryRequest request) {
        return RepositoryResponse.from(repositoryService.createRepository(request));
    }

    @GetMapping("/{id}")
    public RepositoryResponse getRepositoryById(@PathVariable Long id) {
        return RepositoryResponse.from(repositoryService.getRepositoryById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRepository(@PathVariable Long id) {
        repositoryService.deleteRepository(id);
        return ResponseEntity.noContent().build();
    }
}
