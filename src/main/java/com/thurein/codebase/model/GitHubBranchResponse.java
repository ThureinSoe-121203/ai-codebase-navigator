package com.thurein.codebase.model;

public record GitHubBranchResponse(
        String name,
        Commit commit
) {
    public record Commit(String sha) {
    }
}
