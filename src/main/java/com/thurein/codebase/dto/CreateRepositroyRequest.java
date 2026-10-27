package com.thurein.codebase.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateRepositroyRequest(

        @NotBlank(message = "Repository name is required")
        String name,

        @NotBlank(message = "GitHub URL is required")
        @Pattern(regexp = "^https://github\\.com/[^/]+/[^/]+?$",message = "GitHub URL must be a valid repository URL")
        String githubUrl
) {
}
