package com.thurein.codebase.repository;

import com.thurein.codebase.entity.IndexingJob;
import com.thurein.codebase.entity.IndexingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.Optional;

public interface IndexingJobRepository extends JpaRepository<IndexingJob, Long> {
    Optional<IndexingJob> findFirstByRepositoryIdAndCommitShaAndStatus(
            Long repositoryId, String commitSha, IndexingStatus status);

    boolean existsByRepositoryIdAndStatus(Long repositoryId, IndexingStatus status);

    Optional<IndexingJob> findFirstByRepositoryIdAndStatus(Long repositoryId, IndexingStatus status);

    @Modifying
    void deleteByRepositoryId(Long repositoryId);
}
