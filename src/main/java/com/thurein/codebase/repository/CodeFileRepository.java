package com.thurein.codebase.repository;

import com.thurein.codebase.entity.CodeFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

public interface CodeFileRepository extends JpaRepository<CodeFile, Long> {
    @Modifying
    void deleteByRepositoryId(Long repositoryId);
    long countByRepositoryId(Long repositoryId);
}
