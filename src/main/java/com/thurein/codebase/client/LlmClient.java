package com.thurein.codebase.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Client for an OpenAI-compatible AI provider (chat completions + embeddings).
 * The base URL is configurable, so another compatible provider can be used by
 * changing configuration only. The API key comes from the OPENAI_API_KEY
 * environment variable and is never stored in source code.
 */
@Component
public class LlmClient {

    private final RestClient restClient;
    private final String apiKey;
    private final String chatModel;
    private final String embeddingModel;

    public LlmClient(RestClient.Builder builder,
                     @Value("${app.ai.base-url:https://api.openai.com}") String baseUrl,
                     @Value("${app.ai.api-key:}") String apiKey,
                     @Value("${app.ai.chat-model:gpt-4o-mini}") String chatModel,
                     @Value("${app.ai.embedding-model:text-embedding-3-small}") String embeddingModel) {
        this.apiKey = apiKey;
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        RestClient.Builder b = builder.baseUrl(baseUrl);
        if (apiKey != null && !apiKey.isBlank()) {
            b = b.defaultHeader("Authorization", "Bearer " + apiKey);
        }
        this.restClient = b.build();
    }

    /** True when an API key is configured and AI calls can be made. */
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String chat(String systemPrompt, String userPrompt) {
        ChatResponse response = restClient.post()
                .uri("/v1/chat/completions")
                .body(new ChatRequest(chatModel, List.of(
                        new Message("system", systemPrompt),
                        new Message("user", userPrompt)), 0.2))
                .retrieve()
                .body(ChatResponse.class);
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("AI provider returned an empty response");
        }
        return response.choices().get(0).message().content();
    }

    public float[] embed(String text) {
        EmbeddingResponse response = restClient.post()
                .uri("/v1/embeddings")
                .body(new EmbeddingRequest(embeddingModel, text))
                .retrieve()
                .body(EmbeddingResponse.class);
        if (response == null || response.data() == null || response.data().isEmpty()) {
            throw new IllegalStateException("AI provider returned no embedding");
        }
        List<Double> values = response.data().get(0).embedding();
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i).floatValue();
        }
        return result;
    }

    private record Message(String role, String content) {
    }

    private record ChatRequest(String model, List<Message> messages, double temperature) {
    }

    private record ChatResponse(List<Choice> choices) {
        private record Choice(Message message) {
        }
    }

    private record EmbeddingRequest(String model, String input) {
    }

    private record EmbeddingResponse(List<EmbeddingData> data) {
        private record EmbeddingData(List<Double> embedding) {
        }
    }
}
