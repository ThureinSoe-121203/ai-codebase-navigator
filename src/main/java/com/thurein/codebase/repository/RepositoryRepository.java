package com.thurein.codebase.repository;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryRepository extends JpaRepository<Repository, Long> {

    boolean existsByGithubUrl(String githubUrl);
}
