package com.thurein.codebase.service;

import com.thurein.codebase.entity.CodeChunk;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.model.RetrievedChunk;
import com.thurein.codebase.repository.CodeChunkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Phase 1 Fix 2: retrieval needs a real relevance threshold so the chat can
 * abstain (insufficient evidence) instead of citing irrelevant code.
 */
@ExtendWith(MockitoExtension.class)
class RetrievalServiceTest {

    @Mock
    private CodeChunkRepository codeChunkRepository;
    @Mock
    private EmbeddingService embeddingService;

    @InjectMocks
    private RetrievalService retrievalService;

    private Repository repository;
    private CodeChunk chunk;

    @BeforeEach
    void setUp() {
        repository = new Repository();
        repository.setId(1L);
        chunk = new CodeChunk();
        chunk.setContent("public class AuthService { boolean login() { return true; } }");
        chunk.setEmbedding("0.1,0.2,0.3");
        when(codeChunkRepository.findByRepositoryIdWithFile(1L)).thenReturn(List.of(chunk));
    }

    @Test
    void unrelatedQuestion_returnsNoEvidence() {
        float[] questionVector = {1f, 0f, 0f};
        float[] chunkVector = {0f, 1f, 0f};
        when(embeddingService.embed(any())).thenReturn(questionVector);
        when(embeddingService.parse("0.1,0.2,0.3")).thenReturn(chunkVector);
        // Cosine -0.9 -> normalized semantic 0.05, far below the 0.60 threshold.
        when(embeddingService.cosineSimilarity(questionVector, chunkVector)).thenReturn(-0.9);

        List<RetrievedChunk> result = retrievalService.retrieve(repository, "How do I bake bread?", 6);

        assertTrue(result.isEmpty(), "weak semantic match with no keyword hit must not be evidence");
    }

    @Test
    void strongSemanticMatch_isEvidence() {
        float[] questionVector = {1f, 0f, 0f};
        float[] chunkVector = {1f, 0f, 0f};
        when(embeddingService.embed(any())).thenReturn(questionVector);
        when(embeddingService.parse("0.1,0.2,0.3")).thenReturn(chunkVector);
        // Cosine 0.8 -> normalized semantic 0.9, above the threshold.
        when(embeddingService.cosineSimilarity(questionVector, chunkVector)).thenReturn(0.8);

        List<RetrievedChunk> result = retrievalService.retrieve(repository, "How does authentication work?", 6);

        assertEquals(1, result.size());
    }

    @Test
    void keywordHit_isEvidenceEvenWithWeakSemantic() {
        float[] questionVector = {1f, 0f, 0f};
        float[] chunkVector = {0f, 1f, 0f};
        when(embeddingService.embed(any())).thenReturn(questionVector);
        when(embeddingService.parse("0.1,0.2,0.3")).thenReturn(chunkVector);
        when(embeddingService.cosineSimilarity(questionVector, chunkVector)).thenReturn(-0.9);

        // "login" appears literally in the chunk content.
        List<RetrievedChunk> result = retrievalService.retrieve(repository, "Where is login handled?", 6);

        assertEquals(1, result.size());
    }

    @Test
    void dimensionMismatch_fallsBackToKeywordOnly() {
        float[] questionVector = {1f, 0f, 0f};
        float[] wrongSizeVector = {1f, 0f};
        when(embeddingService.embed(any())).thenReturn(questionVector);
        when(embeddingService.parse("0.1,0.2,0.3")).thenReturn(wrongSizeVector);

        List<RetrievedChunk> result = retrievalService.retrieve(repository, "How do I bake bread?", 6);

        assertTrue(result.isEmpty(), "mismatched dimensions must not produce semantic evidence");
    }

    @Test
    void keywordOnlyMode_stillRequiresKeywordHit() {
        when(embeddingService.embed(any())).thenReturn(null);

        assertTrue(retrievalService.retrieve(repository, "How do I bake bread?", 6).isEmpty());
        assertEquals(1, retrievalService.retrieve(repository, "Where is login handled?", 6).size());
    }
}
