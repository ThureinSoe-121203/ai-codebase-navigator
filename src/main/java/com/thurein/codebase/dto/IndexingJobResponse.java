package com.thurein.codebase.dto;

import com.thurein.codebase.entity.IndexingJob;
import com.thurein.codebase.entity.IndexingStatus;

import java.time.LocalDateTime;

public record IndexingJobResponse(
        Long id,
        Long repositoryId,
        String commitSha,
        IndexingStatus status,
        int filesIndexed,
        int chunksCreated,
        String errorMessage,
        LocalDateTime startedAt,
        LocalDateTime finishedAt
) {
    public static IndexingJobResponse from(IndexingJob job) {
        return new IndexingJobResponse(
                job.getId(),
                job.getRepository().getId(),
                job.getCommitSha(),
                job.getStatus(),
                job.getFilesIndexed(),
                job.getChunksCreated(),
                job.getErrorMessage(),
                job.getStartedAt(),
                job.getFinishedAt());
    }
}
