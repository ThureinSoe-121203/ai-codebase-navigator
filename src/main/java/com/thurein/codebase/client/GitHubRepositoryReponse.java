package com.thurein.codebase.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubRepositoryReponse(
        String name,
        String description,
        String language,

        @JsonProperty("default_branch")
        String defaultBranch,

        @JsonProperty("stargazers_count")
        int stargazersCount
) {
}
