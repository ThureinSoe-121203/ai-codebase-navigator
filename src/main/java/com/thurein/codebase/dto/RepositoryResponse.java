package com.thurein.codebase.dto;

import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.entity.RepositoryStatus;

import java.time.LocalDateTime;

/** API response shape for a repository; keeps the JPA entity off the wire. */
public record RepositoryResponse(
        Long id,
        String name,
        String githubUrl,
        String defaultBranch,
        RepositoryStatus status,
        String lastCommitSha,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static RepositoryResponse from(Repository repository) {
        return new RepositoryResponse(
                repository.getId(),
                repository.getName(),
                repository.getGithubUrl(),
                repository.getDefaultBranch(),
                repository.getStatus(),
                repository.getLastCommitSha(),
                repository.getCreatedAt(),
                repository.getUpdatedAt());
    }
}
