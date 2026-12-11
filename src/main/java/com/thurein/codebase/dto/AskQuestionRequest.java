package com.thurein.codebase.dto;

import jakarta.validation.constraints.NotBlank;

public record AskQuestionRequest(

        @NotBlank(message = "Question is required")
        String question,

        /** Null starts a new conversation; a value continues an existing one. */
        Long conversationId
) {
}
