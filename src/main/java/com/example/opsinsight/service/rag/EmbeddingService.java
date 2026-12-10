package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.embeddings.CreateEmbeddingResponse;
import com.openai.models.embeddings.EmbeddingCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * Generates text embeddings via the OpenAI Embeddings API.
 * Returns no vector when the API key is missing; ingestion rejects such chunks.
 * Note: the OpenAI Java SDK 2.x returns List<Float> for embeddings.
 */
@Service
public class EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);

    private final RagConfig ragConfig;
    private final ObjectMapper objectMapper;

    public EmbeddingService(RagConfig ragConfig, ObjectMapper objectMapper) {
        this.ragConfig = ragConfig;
        this.objectMapper = objectMapper;
    }

    /**
     * Generate an embedding vector for the given text.
     *
     * @param text the text to embed
     * @return list of floats representing the embedding, or empty list if
     *         unavailable
     */
    public List<Float> embed(String text) {
        if (!ragConfig.isOpenAiConfigured()) {
            log.warn("OpenAI API key not configured — embeddings will not be generated.");
            return Collections.emptyList();
        }
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }

        // Truncate to 8000 chars to stay well within the 8192-token model limit
        String input = text.length() > 8000 ? text.substring(0, 8000) : text;

        try {
            OpenAIClient client = OpenAIOkHttpClient.builder()
                    .apiKey(ragConfig.getOpenAiApiKey())
                    .build();

            EmbeddingCreateParams params = EmbeddingCreateParams.builder()
                    .input(input)
                    .model(ragConfig.getEmbeddingModel())
                    .build();

            CreateEmbeddingResponse response = client.embeddings().create(params);
            return response.data().get(0).embedding();

        } catch (Exception e) {
            log.error("Failed to generate embedding: {}", e.getMessage(), e);
            throw new IllegalStateException("OpenAI embedding request failed.", e);
        }
    }

    /** Serialize a float list to its JSON representation for DB storage. */
    public String toJson(List<Float> embedding) {
        if (embedding == null || embedding.isEmpty())
            return null;
        try {
            return objectMapper.writeValueAsString(embedding);
        } catch (Exception e) {
            log.error("Failed to serialize embedding: {}", e.getMessage(), e);
            throw new IllegalStateException("Failed to serialize embedding.", e);
        }
    }

    /** Deserialize a JSON string back to a float list. */
    public List<Float> fromJson(String json) {
        if (json == null || json.isBlank())
            return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Float>>() {
            });
        } catch (Exception e) {
            log.error("Failed to deserialize embedding: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
