package com.thurein.codebase.model;

import java.util.List;

public record GitHubTreeResponse(
        String sha,
        List<TreeEntry> tree,
        boolean truncated
) {
    public record TreeEntry(
            String path,
            String type,
            Long size
    ) {
    }
}
