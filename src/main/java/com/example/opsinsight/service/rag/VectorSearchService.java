package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import com.example.opsinsight.entity.DocumentChunk;
import com.example.opsinsight.repository.DocumentChunkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Retrieves the most semantically similar document chunks for a query
 * embedding.
 * Uses in-memory cosine similarity since embeddings are stored in MySQL as JSON
 * arrays.
 * Adequate for typical knowledge-base sizes (< 100k chunks).
 */
@Service
public class VectorSearchService {

    private static final Logger log = LoggerFactory.getLogger(VectorSearchService.class);

    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingService embeddingService;
    private final RagConfig ragConfig;

    public VectorSearchService(DocumentChunkRepository chunkRepository,
            EmbeddingService embeddingService,
            RagConfig ragConfig) {
        this.chunkRepository = chunkRepository;
        this.embeddingService = embeddingService;
        this.ragConfig = ragConfig;
    }

    public record ScoredChunk(DocumentChunk chunk, double score) {
    }

    /**
     * Find the top-K most relevant chunks for the given query text.
     */
    public List<ScoredChunk> search(String query) {
        List<Float> queryEmbedding = embeddingService.embed(query);
        if (queryEmbedding.isEmpty()) {
            log.warn("No query embedding generated; returning empty results.");
            return List.of();
        }
        return searchByEmbedding(queryEmbedding);
    }

    /**
     * Find top-K chunks most similar to the given pre-computed embedding.
     */
    public List<ScoredChunk> searchByEmbedding(List<Float> queryEmbedding) {
        if (queryEmbedding == null || queryEmbedding.isEmpty()) {
            return List.of();
        }

        List<DocumentChunk> candidates = chunkRepository.findByEmbeddingJsonIsNotNull();

        if (candidates.isEmpty()) {
            log.warn("No embedded chunks found in the database.");
            return List.of();
        }

        if (candidates.size() > 50_000) {
            log.warn("Large candidate set ({} chunks) for cosine search — consider adding a vector index.",
                    candidates.size());
        }

        double[] queryVec = toDoubleArray(queryEmbedding);

        return candidates.parallelStream()
                .map(chunk -> {
                    List<Float> chunkEmbedding = embeddingService.fromJson(chunk.getEmbeddingJson());
                    if (chunkEmbedding.isEmpty() || chunkEmbedding.size() != queryVec.length)
                        return new ScoredChunk(chunk, -1.0);
                    double score = cosineSimilarity(queryVec, toDoubleArray(chunkEmbedding));
                    return new ScoredChunk(chunk, score);
                })
                .filter(sc -> sc.score() > -0.5)
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(ragConfig.getTopK())
                .collect(Collectors.toList());
    }

    private double cosineSimilarity(double[] a, double[] b) {
        if (a.length != b.length)
            return 0.0;
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0 ? 0.0 : dot / denom;
    }

    private double[] toDoubleArray(List<Float> list) {
        double[] arr = new double[list.size()];
        for (int i = 0; i < list.size(); i++)
            arr[i] = list.get(i);
        return arr;
    }
}
