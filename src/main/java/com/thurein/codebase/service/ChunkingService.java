package com.thurein.codebase.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits file content into overlapping line-based chunks (design section 7.3).
 * Each chunk remembers its 1-based line range so answers can cite exact locations.
 * Structure-aware chunking (per method/class) is a later improvement; line windows
 * with overlap are the honest baseline and never lose code at a boundary.
 */
@Service
public class ChunkingService {

    static final int MAX_LINES = 45;
    static final int MAX_CHARS = 1500;
    static final int OVERLAP_LINES = 6;

    public record ChunkData(int index, int startLine, int endLine, String text) {
    }

    public List<ChunkData> chunk(String content) {
        List<ChunkData> chunks = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return chunks;
        }
        // Default split drops trailing empty strings, so a file ending with a
        // newline does not gain a phantom extra line.
        String[] lines = content.split("\n");
        int start = 0;
        int index = 0;
        while (start < lines.length) {
            int end = Math.min(start + MAX_LINES, lines.length);
            // Shrink the window if it exceeds the character budget.
            while (end > start + 1 && joinedLength(lines, start, end) > MAX_CHARS) {
                end--;
            }
            String text = String.join("\n", java.util.Arrays.copyOfRange(lines, start, end)).strip();
            if (!text.isBlank()) {
                chunks.add(new ChunkData(index++, start + 1, end, text));
            }
            if (end >= lines.length) {
                break;
            }
            int next = end - OVERLAP_LINES;
            start = (next > start) ? next : end;
        }
        return chunks;
    }

    private int joinedLength(String[] lines, int start, int end) {
        int length = 0;
        for (int i = start; i < end; i++) {
            length += lines[i].length() + 1;
        }
        return length;
    }
}
