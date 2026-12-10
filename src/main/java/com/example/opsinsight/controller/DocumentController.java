package com.example.opsinsight.controller;

import com.example.opsinsight.dto.DocumentDTO;
import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.service.rag.DocumentManagementService;
import com.example.opsinsight.service.rag.DocumentProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * REST API for document upload, listing, status polling, and deletion.
 * Base path: /api/documents
 */
@RestController
@RequestMapping("/api/documents")
@CrossOrigin(origins = "*")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    private final DocumentProcessingService processingService;
    private final DocumentManagementService managementService;

    public DocumentController(DocumentProcessingService processingService,
                               DocumentManagementService managementService) {
        this.processingService = processingService;
        this.managementService = managementService;
    }

    /**
     * POST /api/documents/upload
     * Accepts a multipart/form-data file field named "file".
     * Saves the file, records metadata, and kicks off async processing.
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadDocument(@RequestParam("file") MultipartFile file) {
        try {
            processingService.validateFile(file);
            KnowledgeDocument doc = processingService.saveDocumentMetadata(file);
            processingService.processDocumentAsync(doc.getId());

            DocumentDTO dto = managementService.getDocument(doc.getId());
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Upload failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Upload failed: " + e.getMessage()));
        }
    }

    /**
     * GET /api/documents
     * Returns all documents with their current processing status.
     */
    @GetMapping
    public ResponseEntity<List<DocumentDTO>> listDocuments() {
        return ResponseEntity.ok(managementService.listDocuments());
    }

    /**
     * GET /api/documents/{id}
     * Returns a single document's metadata and status.
     */
    @GetMapping("/{id}")
    public ResponseEntity<DocumentDTO> getDocument(@PathVariable Long id) {
        return ResponseEntity.ok(managementService.getDocument(id));
    }

    /**
     * DELETE /api/documents/{id}
     * Removes the document, its stored file, and all associated chunks/embeddings.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable Long id) {
        processingService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }
}
