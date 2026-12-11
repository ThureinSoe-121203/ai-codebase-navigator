package com.thurein.codebase.util;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Parses and validates a GitHub repository URL into owner + repository name.
 * Keeping this in one component means the service never does ad-hoc string
 * splitting, and invalid input fails in exactly one place.
 */
@Component
public class GitHubUrlParser {

    private static final String PREFIX = "https://github.com/";
    private static final Pattern SEGMENT = Pattern.compile("[A-Za-z0-9_.-]+");

    public record OwnerRepo(String owner, String repo) {
    }

    public OwnerRepo parse(String githubUrl) {
        if (githubUrl == null || !githubUrl.startsWith(PREFIX)) {
            throw new IllegalArgumentException("GitHub URL must start with " + PREFIX);
        }
        String path = githubUrl.substring(PREFIX.length());
        if (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        if (path.endsWith(".git")) {
            path = path.substring(0, path.length() - 4);
        }
        String[] parts = path.split("/");
        if (parts.length != 2
                || !SEGMENT.matcher(parts[0]).matches()
                || !SEGMENT.matcher(parts[1]).matches()) {
            throw new IllegalArgumentException(
                    "GitHub URL must look like https://github.com/{owner}/{repository}");
        }
        return new OwnerRepo(parts[0], parts[1]);
    }
}
