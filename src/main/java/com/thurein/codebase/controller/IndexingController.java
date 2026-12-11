package com.thurein.codebase.controller;

import com.thurein.codebase.dto.IndexingJobResponse;
import com.thurein.codebase.service.IndexingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class IndexingController {

    private final IndexingService indexingService;

    public IndexingController(IndexingService indexingService) {
        this.indexingService = indexingService;
    }

    /** Starts indexing in the background; poll the job endpoint for progress. */
    @PostMapping("/api/repositories/{id}/index")
    public ResponseEntity<IndexingJobResponse> startIndexing(@PathVariable Long id) {
        return ResponseEntity.accepted()
                .body(IndexingJobResponse.from(indexingService.startIndexing(id)));
    }

    @GetMapping("/api/indexing-jobs/{jobId}")
    public IndexingJobResponse getJob(@PathVariable Long jobId) {
        return IndexingJobResponse.from(indexingService.getJob(jobId));
    }
}
