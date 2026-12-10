package com.example.opsinsight.service.rag;

import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.entity.KnowledgeDocument.DocumentStatus;
import com.example.opsinsight.repository.KnowledgeDocumentRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DocumentStatusServiceTest {

    @Test
    void persistsProcessingReadyAndFailedTransitions() {
        KnowledgeDocumentRepository repository = mock(KnowledgeDocumentRepository.class);
        KnowledgeDocument document = new KnowledgeDocument();
        when(repository.findById(42L)).thenReturn(Optional.of(document));
        DocumentStatusService service = new DocumentStatusService(repository);

        service.markProcessing(42L);
        assertEquals(DocumentStatus.PROCESSING, document.getStatus());

        service.markReady(42L, 3, "Processed successfully.");
        assertEquals(DocumentStatus.READY, document.getStatus());
        assertEquals(3, document.getChunkCount());
        assertNotNull(document.getProcessedAt());

        service.markFailed(42L, "Embedding failed.");
        assertEquals(DocumentStatus.FAILED, document.getStatus());
        assertEquals("Embedding failed.", document.getStatusMessage());
    }

    @Test
    void reportsMissingDocumentsInsteadOfSilentlyIgnoringStatusUpdates() {
        KnowledgeDocumentRepository repository = mock(KnowledgeDocumentRepository.class);
        DocumentStatusService service = new DocumentStatusService(repository);

        assertThrows(IllegalStateException.class, () -> service.markProcessing(404L));
    }
}
