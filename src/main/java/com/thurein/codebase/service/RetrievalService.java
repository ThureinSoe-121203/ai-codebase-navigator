package com.thurein.codebase.service;

import com.thurein.codebase.entity.CodeChunk;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.model.RetrievedChunk;
import com.thurein.codebase.repository.CodeChunkRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Hybrid retrieval (design section 8.4): semantic similarity from embeddings when
 * available, combined with plain keyword matching so the system still works with
 * no AI provider configured. Scores are computed in memory; at portfolio scale
 * (hundreds of files) that is fast enough and keeps the design free of a separate
 * vector database. The interface would stay the same if a vector store replaced
 * the in-memory scan later.
 */
@Service
public class RetrievalService {

    /**
     * Phase 1 Fix 2: a chunk is evidence only when it has a keyword hit or its
     * normalized semantic score reaches this threshold (cosine >= ~0.2). Below
     * that, the chunk is treated as no evidence so ChatService can abstain
     * instead of citing irrelevant code.
     */
    static final double SEMANTIC_THRESHOLD = 0.60;

    private final CodeChunkRepository codeChunkRepository;
    private final EmbeddingService embeddingService;

    public RetrievalService(CodeChunkRepository codeChunkRepository,
                            EmbeddingService embeddingService) {
        this.codeChunkRepository = codeChunkRepository;
        this.embeddingService = embeddingService;
    }

    public List<RetrievedChunk> retrieve(Repository repository, String question, int topK) {
        List<CodeChunk> chunks = codeChunkRepository.findByRepositoryIdWithFile(repository.getId());
        if (chunks.isEmpty()) {
            return List.of();
        }
        List<String> terms = tokenize(question);
        float[] questionEmbedding = embeddingService.embed(question);

        return chunks.stream()
                .map(chunk -> new RetrievedChunk(chunk,
                        score(chunk, terms, questionEmbedding)))
                .filter(rc -> rc.score() > 0.0)
                .sorted(Comparator.comparingDouble(RetrievedChunk::score).reversed())
                .limit(topK)
                .toList();
    }

    private double score(CodeChunk chunk, List<String> terms, float[] questionEmbedding) {
        double keyword = keywordScore(chunk.getContent(), terms);
        if (questionEmbedding != null) {
            float[] chunkEmbedding = embeddingService.parse(chunk.getEmbedding());
            // Dimension mismatch (e.g. embedding model changed): skip the
            // semantic score for this chunk instead of trusting a bogus value.
            if (chunkEmbedding != null && chunkEmbedding.length == questionEmbedding.length) {
                double semantic = (embeddingService.cosineSimilarity(questionEmbedding, chunkEmbedding) + 1.0) / 2.0;
                if (keyword <= 0.0 && semantic < SEMANTIC_THRESHOLD) {
                    return 0.0; // Not evidence: filtered out, enables abstention.
                }
                // Semantic match dominates; keyword overlap breaks ties toward literal hits.
                return 0.7 * semantic + 0.3 * keyword;
            }
        }
        return keyword;
    }

    private double keywordScore(String content, List<String> terms) {
        if (terms.isEmpty()) {
            return 0.0;
        }
        String lower = content.toLowerCase(Locale.ROOT);
        int hits = 0;
        for (String term : terms) {
            int count = 0;
            int from = 0;
            while ((from = lower.indexOf(term, from)) >= 0) {
                count++;
                from += term.length();
                if (count >= 5) {
                    break;
                }
            }
            hits += count;
        }
        return Math.min(1.0, hits / (terms.size() * 2.0));
    }

    private List<String> tokenize(String text) {
        if (text == null) {
            return List.of();
        }
        return List.of(text.toLowerCase(Locale.ROOT).split("[^a-z0-9_]+")).stream()
                .filter(t -> t.length() > 2)
                .distinct()
                .toList();
    }
}
