package com.thurein.codebase.client;

import com.thurein.codebase.model.GitHubRepositoryResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Live integration test: calls the real GitHub API, so it needs internet
 * access and a running MySQL (the full application context boots).
 */
@SpringBootTest
public class GitHubClientTest {

    @Autowired
    private GitHubClient gitHubClient;

    @Test
    void shouldGetRepositoryFromGitHub() {
        GitHubRepositoryResponse response = gitHubClient.getRepository(
                "ThureinSoe-121203",
                "employee_management"
        );
        assertNotNull(response);
        assertEquals("employee_management", response.name());
        assertNotNull(response.defaultBranch());

        System.out.println("Repository: " + response.name());
        System.out.println("Default Branch: " + response.defaultBranch());
        System.out.println("Language: " + response.language());
    }
}
