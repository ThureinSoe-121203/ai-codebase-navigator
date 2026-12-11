package com.thurein.codebase.repository;

import com.thurein.codebase.entity.CodeChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CodeChunkRepository extends JpaRepository<CodeChunk, Long> {
    @Query("select c from CodeChunk c join fetch c.codeFile where c.repository.id = :repositoryId")
    List<CodeChunk> findByRepositoryIdWithFile(@Param("repositoryId") Long repositoryId);
    @Modifying
    void deleteByRepositoryId(Long repositoryId);
}
