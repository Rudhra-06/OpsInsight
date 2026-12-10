package com.example.opsinsight.service.rag;

import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.repository.DocumentChunkRepository;
import com.example.opsinsight.repository.KnowledgeDocumentRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChunkPersistenceServiceTest {

    @Test
    void refusesToPersistChunksWithoutEmbeddings() {
        DocumentChunkRepository chunkRepository = mock(DocumentChunkRepository.class);
        KnowledgeDocumentRepository documentRepository = mock(KnowledgeDocumentRepository.class);
        EmbeddingService embeddingService = mock(EmbeddingService.class);
        when(documentRepository.findById(7L)).thenReturn(Optional.of(new KnowledgeDocument()));
        when(embeddingService.embed("content")).thenReturn(List.of());

        ChunkPersistenceService service = new ChunkPersistenceService(
                chunkRepository, documentRepository, embeddingService);

        assertThrows(IllegalStateException.class,
                () -> service.saveChunks(7L, List.of(new ChunkingService.Chunk(0, "content", 1))));
        verify(chunkRepository, never()).saveAll(anyList());
    }

    @Test
    void rejectsEmptyChunkBatches() {
        ChunkPersistenceService service = new ChunkPersistenceService(
                mock(DocumentChunkRepository.class),
                mock(KnowledgeDocumentRepository.class),
                mock(EmbeddingService.class));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.saveChunks(7L, List.of()));
        assertEquals("No chunks were generated for document 7.", error.getMessage());
    }
}
