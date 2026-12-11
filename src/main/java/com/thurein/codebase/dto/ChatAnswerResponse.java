package com.thurein.codebase.dto;

import java.util.List;

public record ChatAnswerResponse(
        Long conversationId,
        String answer,
        List<Citation> citations,
        boolean insufficientEvidence
) {
    /** A source reference backing part of the answer (design section 8.3). */
    public record Citation(
            String filePath,
            int startLine,
            int endLine,
            String snippet
    ) {
    }
}
