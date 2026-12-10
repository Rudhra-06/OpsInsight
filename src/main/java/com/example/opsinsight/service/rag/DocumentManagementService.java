package com.example.opsinsight.service.rag;

import com.example.opsinsight.dto.DocumentDTO;
import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.repository.KnowledgeDocumentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Read-only document management: listing, status checks.
 * Mutations (upload, delete) live in DocumentProcessingService.
 */
@Service
public class DocumentManagementService {

    private final KnowledgeDocumentRepository docRepository;

    public DocumentManagementService(KnowledgeDocumentRepository docRepository) {
        this.docRepository = docRepository;
    }

    public List<DocumentDTO> listDocuments() {
        return docRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public DocumentDTO getDocument(Long id) {
        KnowledgeDocument doc = docRepository.findById(id)
                .orElseThrow(() -> new com.example.opsinsight.exception.ResourceNotFoundException(
                        "Document not found with id: " + id));
        return toDTO(doc);
    }

    private DocumentDTO toDTO(KnowledgeDocument doc) {
        return new DocumentDTO(
                doc.getId(),
                doc.getOriginalFileName(),
                doc.getContentType(),
                doc.getFileSize(),
                doc.getStatus(),
                doc.getStatusMessage(),
                doc.getChunkCount(),
                doc.getUploadedAt(),
                doc.getProcessedAt()
        );
    }
}
