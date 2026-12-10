package com.example.opsinsight.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Holds all RAG-related configuration values read from application.properties
 * or environment variables. No secrets are hardcoded here.
 *
 * Also provides the shared ObjectMapper bean used by RAG services for
 * serializing/deserializing embedding vectors and source references.
 */
@Configuration
public class RagConfig {

    @Value("${openai.api.key:}")
    private String openAiApiKey;

    @Value("${openai.embedding.model:text-embedding-3-small}")
    private String embeddingModel;

    @Value("${openai.chat.model:gpt-4o-mini}")
    private String chatModel;

    @Value("${rag.storage.dir:${user.home}/opsinsight-docs}")
    private String storageDir;

    @Value("${rag.chunk.size:800}")
    private int chunkSize;

    @Value("${rag.chunk.overlap:120}")
    private int chunkOverlap;

    @Value("${rag.retrieval.top-k:5}")
    private int topK;

    public String getOpenAiApiKey() {
        return openAiApiKey;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public String getChatModel() {
        return chatModel;
    }

    public String getStorageDir() {
        return storageDir;
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public int getChunkOverlap() {
        return chunkOverlap;
    }

    public int getTopK() {
        return topK;
    }

    public boolean isOpenAiConfigured() {
        return openAiApiKey != null && !openAiApiKey.isBlank();
    }

    /**
     * Provides a plain ObjectMapper for JSON serialization of float arrays
     * and DTO structures inside RAG services.
     * Declared here because Spring Boot 4 (spring-boot-starter-webmvc) does not
     * always auto-expose an ObjectMapper bean when Jackson auto-configuration
     * is not on the classpath.
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
