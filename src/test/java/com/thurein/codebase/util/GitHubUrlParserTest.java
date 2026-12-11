package com.thurein.codebase.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GitHubUrlParserTest {

    private final GitHubUrlParser parser = new GitHubUrlParser();

    @Test
    void parsesStandardUrl() {
        GitHubUrlParser.OwnerRepo result = parser.parse("https://github.com/spring-projects/spring-boot");
        assertEquals("spring-projects", result.owner());
        assertEquals("spring-boot", result.repo());
    }

    @Test
    void toleratesTrailingSlashAndGitSuffix() {
        assertEquals("repo", parser.parse("https://github.com/owner/repo/").repo());
        assertEquals("repo", parser.parse("https://github.com/owner/repo.git").repo());
    }

    @Test
    void rejectsNonGitHubUrl() {
        assertThrows(IllegalArgumentException.class,
                () -> parser.parse("https://example.com/owner/repo"));
    }

    @Test
    void rejectsMissingRepoSegment() {
        assertThrows(IllegalArgumentException.class,
                () -> parser.parse("https://github.com/onlyowner"));
    }

    @Test
    void rejectsExtraPathSegments() {
        assertThrows(IllegalArgumentException.class,
                () -> parser.parse("https://github.com/owner/repo/tree/main"));
    }
}
