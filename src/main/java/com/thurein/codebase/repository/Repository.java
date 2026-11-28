package com.thurein.codebase.repository;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "repositories")
@Getter
@Setter
public class Repository {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false,unique = true)
    private String githubUrl;

    private String defaultBranch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RepositoryStatus status;

    @Column(nullable = false,updatable = false)
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

        if(status == null) {
            status = RepositoryStatus.PENDING;
        }
    }

    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @PostPersist
    public void prePersist() {
        if (status == null) {
            status = RepositoryStatus.PENDING;
        }
    }

}
