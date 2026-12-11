package com.thurein.codebase.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubRepositoryResponse(
        String name,
        String description,
        String language,

        @JsonProperty("default_branch")
        String defaultBranch,

        @JsonProperty("stargazers_count")
        int stargazersCount
) {
}
