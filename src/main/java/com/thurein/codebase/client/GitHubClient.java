package com.thurein.codebase.client;

import com.thurein.codebase.model.GitHubBranchResponse;
import com.thurein.codebase.model.GitHubRepositoryResponse;
import com.thurein.codebase.model.GitHubTreeResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Thin client over the GitHub REST API. All GitHub access in the project goes
 * through this class, so rate-limit handling or a token can be added in one place.
 * An optional token can be supplied with the GITHUB_TOKEN environment variable
 * (raises the anonymous rate limit); it is never required for public repositories.
 */
@Component
public class GitHubClient {

    private final RestClient restClient;

    public GitHubClient(RestClient.Builder builder,
                        @Value("${github.token:}") String token) {
        RestClient.Builder b = builder.baseUrl("https://api.github.com");
        if (token != null && !token.isBlank()) {
            b = b.defaultHeader("Authorization", "Bearer " + token);
        }
        this.restClient = b.build();
    }

    public GitHubRepositoryResponse getRepository(String owner, String repo) {
        return restClient.get()
                .uri("/repos/{owner}/{repo}", owner, repo)
                .retrieve()
                .body(GitHubRepositoryResponse.class);
    }

    /** Resolves a branch name to the immutable commit SHA at its head. */
    public String getBranchHeadSha(String owner, String repo, String branch) {
        GitHubBranchResponse response = restClient.get()
                .uri("/repos/{owner}/{repo}/branches/{branch}", owner, repo, branch)
                .retrieve()
                .body(GitHubBranchResponse.class);
        if (response == null || response.commit() == null) {
            throw new IllegalStateException("GitHub returned no commit for branch " + branch);
        }
        return response.commit().sha();
    }

    /** Lists every entry (files and directories) of the tree at the given commit, recursively. */
    public GitHubTreeResponse getTree(String owner, String repo, String sha) {
        return restClient.get()
                .uri("/repos/{owner}/{repo}/git/trees/{sha}?recursive=1", owner, repo, sha)
                .retrieve()
                .body(GitHubTreeResponse.class);
    }

    /**
     * Downloads one file as raw text. Uses the raw media type so the response is the
     * file content itself instead of a Base64 envelope.
     */
    public String getFileContent(String owner, String repo, String path) {
        return restClient.get()
                .uri("/repos/{owner}/{repo}/contents/{path}", owner, repo, path)
                .accept(MediaType.valueOf("application/vnd.github.raw+json"))
                .retrieve()
                .body(String.class);
    }
}
