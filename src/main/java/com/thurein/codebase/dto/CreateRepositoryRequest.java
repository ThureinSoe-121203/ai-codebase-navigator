package com.thurein.codebase.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateRepositoryRequest(

        @NotBlank(message = "Repository name is required")
        String name,

        @NotBlank(message = "GitHub URL is required")
        @Pattern(
                regexp = "^https://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+/?$",
                message = "GitHub URL must be a valid repository URL"
        )
        String githubUrl
) {
}
