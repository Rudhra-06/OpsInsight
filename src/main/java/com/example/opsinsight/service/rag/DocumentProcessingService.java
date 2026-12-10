package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.entity.KnowledgeDocument.DocumentStatus;
import com.example.opsinsight.exception.ResourceNotFoundException;
import com.example.opsinsight.repository.DocumentChunkRepository;
import com.example.opsinsight.repository.KnowledgeDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates the full document ingestion pipeline:
 * Upload → Save file → Extract text → Chunk → Embed → Persist chunks.
 *
 * Transaction design:
 * - saveDocumentMetadata: its own short transaction (called before async fork)
 * - processDocumentAsync: @Async, no outer transaction; delegates all DB writes
 * to DocumentStatusService and ChunkPersistenceService beans so that
 * 
 * @Transactional(REQUIRES_NEW) is properly applied via Spring's proxy.
 *                              - deleteDocument: single transaction for atomic
 *                              chunk + record removal
 */
@Service
public class DocumentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingService.class);

    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024; // 20 MB
    private static final List<String> ALLOWED_TYPES = List.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "text/plain");

    private final KnowledgeDocumentRepository docRepository;
    private final DocumentChunkRepository chunkRepository;
    private final TextExtractionService textExtractor;
    private final ChunkingService chunkingService;
    private final RagConfig ragConfig;
    private final DocumentStatusService statusService;
    private final ChunkPersistenceService chunkPersistenceService;

    public DocumentProcessingService(KnowledgeDocumentRepository docRepository,
            DocumentChunkRepository chunkRepository,
            TextExtractionService textExtractor,
            ChunkingService chunkingService,
            RagConfig ragConfig,
            DocumentStatusService statusService,
            ChunkPersistenceService chunkPersistenceService) {
        this.docRepository = docRepository;
        this.chunkRepository = chunkRepository;
        this.textExtractor = textExtractor;
        this.chunkingService = chunkingService;
        this.ragConfig = ragConfig;
        this.statusService = statusService;
        this.chunkPersistenceService = chunkPersistenceService;
    }

    // ─── Validation ──────────────────────────────────────────────────────────

    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty or missing.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File exceeds the 20 MB limit.");
        }
        String ct = normalizeContentType(file.getContentType());
        if (ALLOWED_TYPES.stream().noneMatch(ct::contains)) {
            throw new IllegalArgumentException(
                    "Unsupported file type: " + file.getContentType() +
                            ". Allowed: PDF, DOCX, TXT.");
        }
    }

    private String normalizeContentType(String ct) {
        if (ct == null)
            return "";
        return ct.toLowerCase().split(";")[0].trim();
    }

    // ─── Upload & persist metadata ────────────────────────────────────────────

    @Transactional
    public KnowledgeDocument saveDocumentMetadata(MultipartFile file) throws IOException {
        Path storageDir = Paths.get(ragConfig.getStorageDir());
        Files.createDirectories(storageDir);

        String originalName = file.getOriginalFilename();
        String extension = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.'))
                : "";
        String storedName = UUID.randomUUID() + extension;
        Path targetPath = storageDir.resolve(storedName);

        file.transferTo(targetPath.toFile());

        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setOriginalFileName(originalName);
        doc.setStoredFileName(storedName);
        doc.setContentType(file.getContentType());
        doc.setFileSize(file.getSize());
        doc.setStatus(DocumentStatus.PENDING);

        return docRepository.save(doc);
    }

    // ─── Async pipeline ───────────────────────────────────────────────────────

    /**
     * Runs the full pipeline asynchronously.
     * No @Transactional here — each sub-step uses its own transaction via
     * dedicated beans so Spring proxy intercepts correctly.
     */
    @Async
    public void processDocumentAsync(Long documentId) {
        try {
            // Commit PROCESSING immediately so polling/status endpoints see it
            statusService.markProcessing(documentId);

            // Plain read — no transaction needed for a single findById
            KnowledgeDocument doc = docRepository.findById(documentId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Document " + documentId + " not found during async processing"));

            Path filePath = Paths.get(ragConfig.getStorageDir()).resolve(doc.getStoredFileName());

            // 1. Extract & clean text
            String rawText = textExtractor.extractText(filePath, doc.getContentType());
            String cleaned = textExtractor.cleanText(rawText);

            if (cleaned.isBlank()) {
                statusService.markFailed(documentId,
                        "No text could be extracted from the document.");
                return;
            }

            // 2. Remove any stale chunks (re-upload scenario)
            chunkPersistenceService.deleteChunks(documentId);

            // 3. Chunk the cleaned text
            List<ChunkingService.Chunk> chunks = chunkingService.chunk(cleaned);
            log.info("Document {} split into {} chunks", documentId, chunks.size());

            // 4. Embed and batch-persist (single atomic transaction inside the service)
            int savedCount = chunkPersistenceService.saveChunks(documentId, chunks);

            statusService.markReady(documentId, savedCount,
                    "Processed successfully: " + savedCount + " chunks.");
            log.info("Document {} ready ({} chunks embedded and stored)", documentId, savedCount);

        } catch (Exception e) {
            log.error("Processing failed for document {}: {}", documentId, e.getMessage(), e);
            statusService.markFailed(documentId, "Processing error: " + e.getMessage());
        }
    }

    // ─── Deletion ─────────────────────────────────────────────────────────────

    @Transactional
    public void deleteDocument(Long documentId) {
        KnowledgeDocument doc = docRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Document not found with id: " + documentId));

        // Delete file from disk (best-effort)
        try {
            Path filePath = Paths.get(ragConfig.getStorageDir()).resolve(doc.getStoredFileName());
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.warn("Could not delete stored file for document {}: {}", documentId, e.getMessage());
        }

        // Bulk-delete all associated chunks, then remove the document record
        chunkRepository.deleteByDocumentId(documentId);
        docRepository.delete(doc);
        log.info("Deleted document {} and all its chunks", documentId);
    }
}
