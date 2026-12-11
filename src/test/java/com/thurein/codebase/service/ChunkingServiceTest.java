package com.thurein.codebase.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkingServiceTest {

    private final ChunkingService chunkingService = new ChunkingService();

    @Test
    void smallFileBecomesOneChunk() {
        String content = "line1\nline2\nline3";
        List<ChunkingService.ChunkData> chunks = chunkingService.chunk(content);
        assertEquals(1, chunks.size());
        assertEquals(1, chunks.get(0).startLine());
        assertEquals(3, chunks.get(0).endLine());
    }

    @Test
    void blankContentProducesNoChunks() {
        assertTrue(chunkingService.chunk("   ").isEmpty());
        assertTrue(chunkingService.chunk(null).isEmpty());
    }

    @Test
    void longFileSplitsIntoOverlappingChunksWithLineRanges() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 120; i++) {
            sb.append("line ").append(i).append("\n");
        }
        List<ChunkingService.ChunkData> chunks = chunkingService.chunk(sb.toString());
        assertTrue(chunks.size() >= 3, "expected at least 3 chunks, got " + chunks.size());
        assertEquals(1, chunks.get(0).startLine());
        // Overlap: each chunk starts before the previous one ended.
        for (int i = 1; i < chunks.size(); i++) {
            assertTrue(chunks.get(i).startLine() <= chunks.get(i - 1).endLine(),
                    "chunk " + i + " should overlap the previous chunk");
        }
        // Coverage: the last chunk reaches the final line.
        assertEquals(120, chunks.get(chunks.size() - 1).endLine());
    }
}
