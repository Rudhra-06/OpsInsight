package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import com.example.opsinsight.entity.DocumentChunk;
import com.example.opsinsight.repository.DocumentChunkRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VectorSearchServiceTest {

    @Test
    void ranksByCosineSimilarityAndSkipsInvalidDimensions() {
        DocumentChunkRepository repository = mock(DocumentChunkRepository.class);
        EmbeddingService embeddingService = mock(EmbeddingService.class);
        RagConfig config = new RagConfig();
        ReflectionTestUtils.setField(config, "topK", 2);

        DocumentChunk closest = chunk("[1,0]");
        DocumentChunk orthogonal = chunk("[0,1]");
        DocumentChunk mismatched = chunk("[1,0,0]");
        DocumentChunk malformed = chunk("invalid");

        when(repository.findByEmbeddingJsonIsNotNull())
                .thenReturn(List.of(orthogonal, mismatched, closest, malformed));
        when(embeddingService.fromJson("[1,0]")).thenReturn(List.of(1f, 0f));
        when(embeddingService.fromJson("[0,1]")).thenReturn(List.of(0f, 1f));
        when(embeddingService.fromJson("[1,0,0]")).thenReturn(List.of(1f, 0f, 0f));
        when(embeddingService.fromJson("invalid")).thenReturn(List.of());

        VectorSearchService service = new VectorSearchService(repository, embeddingService, config);
        List<VectorSearchService.ScoredChunk> results = service.searchByEmbedding(List.of(1f, 0f));

        assertEquals(List.of(closest, orthogonal), results.stream()
                .map(VectorSearchService.ScoredChunk::chunk).toList());
        assertEquals(1.0, results.get(0).score());
        assertEquals(0.0, results.get(1).score());
    }

    @Test
    void emptyQueryEmbeddingReturnsNoResultsWithoutReadingCandidates() {
        DocumentChunkRepository repository = mock(DocumentChunkRepository.class);
        EmbeddingService embeddingService = mock(EmbeddingService.class);
        VectorSearchService service = new VectorSearchService(repository, embeddingService, new RagConfig());

        assertTrue(service.searchByEmbedding(List.of()).isEmpty());
        verifyNoInteractions(repository);
    }

    private DocumentChunk chunk(String embeddingJson) {
        DocumentChunk chunk = new DocumentChunk();
        chunk.setEmbeddingJson(embeddingJson);
        return chunk;
    }
}
