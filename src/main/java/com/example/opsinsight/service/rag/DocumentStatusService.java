package com.example.opsinsight.service.rag;

import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.entity.KnowledgeDocument.DocumentStatus;
import com.example.opsinsight.repository.KnowledgeDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Persists document status changes in independent REQUIRES_NEW transactions.
 * Separate bean so @Transactional proxy is correctly applied even when called
 * from an @Async method on another bean.
 */
@Service
public class DocumentStatusService {

    private final KnowledgeDocumentRepository docRepository;

    public DocumentStatusService(KnowledgeDocumentRepository docRepository) {
        this.docRepository = docRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markProcessing(Long documentId) {
        KnowledgeDocument doc = requireDocument(documentId);
        doc.setStatus(DocumentStatus.PROCESSING);
        docRepository.save(doc);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long documentId, String message) {
        KnowledgeDocument doc = requireDocument(documentId);
        doc.setStatus(DocumentStatus.FAILED);
        doc.setStatusMessage(message);
        docRepository.save(doc);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markReady(Long documentId, int chunkCount, String message) {
        KnowledgeDocument doc = requireDocument(documentId);
        doc.setStatus(DocumentStatus.READY);
        doc.setChunkCount(chunkCount);
        doc.setProcessedAt(LocalDateTime.now());
        doc.setStatusMessage(message);
        docRepository.save(doc);
    }

    private KnowledgeDocument requireDocument(Long documentId) {
        return docRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Document " + documentId + " not found while updating its processing status."));
    }
}
