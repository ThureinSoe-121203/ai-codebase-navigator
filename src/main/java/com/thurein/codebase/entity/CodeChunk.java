package com.thurein.codebase.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "code_chunks")
@Getter
@Setter
public class CodeChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "code_file_id", nullable = false)
    private CodeFile codeFile;

    /** Denormalized so retrieval can filter by repository without joins. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repository_id", nullable = false)
    private Repository repository;

    @Column(nullable = false)
    private int chunkIndex;

    /** 1-based line numbers in the original file, used for citations. */
    @Column(nullable = false)
    private int startLine;

    @Column(nullable = false)
    private int endLine;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /**
     * Embedding vector stored as comma-separated floats (JSON would also work).
     * Null when no AI provider is configured; retrieval then uses keyword search only.
     */
    @Column(columnDefinition = "TEXT")
    private String embedding;
}
