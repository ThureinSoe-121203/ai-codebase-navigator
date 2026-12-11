package com.thurein.codebase.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "code_files")
@Getter
@Setter
public class CodeFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repository_id", nullable = false)
    private Repository repository;

    @Column(nullable = false)
    private String commitSha;

    @Column(nullable = false)
    private String path;

    private String language;

    /** SHA-256 hex of the file content, used to detect changes between commits. */
    private String contentHash;

    private long sizeBytes;

    @OneToMany(mappedBy = "codeFile", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CodeChunk> chunks = new ArrayList<>();
}
