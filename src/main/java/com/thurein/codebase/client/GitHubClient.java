package com.thurein.codebase.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GitHubClient {

    private final RestClient restClient;

    public GitHubClient() {
        this.restClient =
                RestClient.builder()
                        .baseUrl("https://api.github.com")
                        .build();
    }

    public GitHubRepositoryReponse getRepository(String owner, String repo){
        return restClient.get().uri("/repos/{owner}/{repo}" , owner, repo)
                .retrieve()
                .body(GitHubRepositoryReponse.class);
    }

    public GitHubRepositoryReponse testRepository() {
        return getRepository(
                "ThureinSoe-121203",
                "employee_management"
        );
    }
}
