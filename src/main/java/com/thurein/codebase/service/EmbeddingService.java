package com.thurein.codebase.service;

import com.thurein.codebase.client.LlmClient;
import org.springframework.stereotype.Service;

/**
 * Turns text into embedding vectors through the AI provider and converts between
 * float arrays and their stored string form. When no API key is configured the
 * service reports itself disabled and the rest of the system falls back to
 * keyword retrieval instead of failing.
 */
@Service
public class EmbeddingService {

    private final LlmClient llmClient;

    public EmbeddingService(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    public boolean isEnabled() {
        return llmClient.isConfigured();
    }

    /** Returns the embedding for the text, or null when disabled or the call fails. */
    public float[] embed(String text) {
        if (!isEnabled()) {
            return null;
        }
        try {
            return llmClient.embed(text);
        } catch (Exception e) {
            return null;
        }
    }

    public String serialize(float[] vector) {
        if (vector == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(vector[i]);
        }
        return sb.toString();
    }

    public float[] parse(String stored) {
        if (stored == null || stored.isBlank()) {
            return null;
        }
        String[] parts = stored.split(",");
        float[] vector = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vector[i] = Float.parseFloat(parts[i]);
        }
        return vector;
    }

    public double cosineSimilarity(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length || a.length == 0) {
            return 0.0;
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
