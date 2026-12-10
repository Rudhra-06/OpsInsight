package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.repository.DocumentChunkRepository;
import com.example.opsinsight.repository.KnowledgeDocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentProcessingServiceTest {

    @TempDir
    Path storageDir;

    private KnowledgeDocumentRepository documentRepository;
    private DocumentChunkRepository chunkRepository;
    private TextExtractionService textExtractionService;
    private ChunkingService chunkingService;
    private DocumentStatusService statusService;
    private ChunkPersistenceService chunkPersistenceService;
    private DocumentProcessingService service;

    @BeforeEach
    void setUp() {
        documentRepository = mock(KnowledgeDocumentRepository.class);
        chunkRepository = mock(DocumentChunkRepository.class);
        textExtractionService = mock(TextExtractionService.class);
        chunkingService = mock(ChunkingService.class);
        statusService = mock(DocumentStatusService.class);
        chunkPersistenceService = mock(ChunkPersistenceService.class);

        RagConfig config = new RagConfig();
        ReflectionTestUtils.setField(config, "storageDir", storageDir.toString());

        service = new DocumentProcessingService(
                documentRepository,
                chunkRepository,
                textExtractionService,
                chunkingService,
                config,
                statusService,
                chunkPersistenceService);
    }

    @Test
    void marksDocumentFailedWhenEmbeddingPersistenceFails() throws Exception {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setStoredFileName("document.txt");
        document.setContentType("text/plain");
        when(documentRepository.findById(9L)).thenReturn(Optional.of(document));
        when(textExtractionService.extractText(any(Path.class), eq("text/plain"))).thenReturn("source text");
        when(textExtractionService.cleanText("source text")).thenReturn("clean text");
        when(chunkingService.chunk("clean text"))
                .thenReturn(List.of(new ChunkingService.Chunk(0, "clean text", 1)));
        when(chunkPersistenceService.saveChunks(eq(9L), any()))
                .thenThrow(new IllegalStateException("Embedding unavailable."));

        service.processDocumentAsync(9L);

        verify(statusService).markProcessing(9L);
        verify(statusService).markFailed(eq(9L), eq("Processing error: Embedding unavailable."));
        verify(statusService, never()).markReady(eq(9L), anyInt(), any(String.class));
    }

    @Test
    void marksEmptyDocumentsFailedBeforeChunkPersistence() throws Exception {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setStoredFileName("empty.txt");
        document.setContentType("text/plain");
        when(documentRepository.findById(10L)).thenReturn(Optional.of(document));
        when(textExtractionService.extractText(any(Path.class), eq("text/plain"))).thenReturn(" ");
        when(textExtractionService.cleanText(" ")).thenReturn("");

        service.processDocumentAsync(10L);

        verify(statusService).markProcessing(10L);
        verify(statusService).markFailed(10L, "No text could be extracted from the document.");
        verify(chunkPersistenceService, never()).saveChunks(eq(10L), any());
    }
}
