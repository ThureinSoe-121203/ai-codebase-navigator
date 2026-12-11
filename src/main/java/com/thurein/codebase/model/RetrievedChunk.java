package com.thurein.codebase.model;

import com.thurein.codebase.entity.CodeChunk;

/** A chunk plus the score retrieval assigned to it for one question. */
public record RetrievedChunk(
        CodeChunk chunk,
        double score
) {
}
