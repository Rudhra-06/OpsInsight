package com.example.opsinsight.service.rag;

import com.example.opsinsight.entity.DocumentChunk;
import com.example.opsinsight.entity.KnowledgeDocument;
import com.example.opsinsight.repository.DocumentChunkRepository;
import com.example.opsinsight.repository.KnowledgeDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles chunk-level database operations in independent transactions.
 * Extracted into a separate Spring bean so that @Transactional(REQUIRES_NEW)
 * is honoured via the proxy — Spring cannot intercept self-invocations on the
 * same bean instance.
 */
@Service
public class ChunkPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(ChunkPersistenceService.class);

    private final DocumentChunkRepository chunkRepository;
    private final KnowledgeDocumentRepository docRepository;
    private final EmbeddingService embeddingService;

    public ChunkPersistenceService(DocumentChunkRepository chunkRepository,
                                   KnowledgeDocumentRepository docRepository,
                                   EmbeddingService embeddingService) {
        this.chunkRepository  = chunkRepository;
        this.docRepository    = docRepository;
        this.embeddingService = embeddingService;
    }

    /**
     * Bulk-deletes all chunks for a document.
     * Runs in its own committed transaction so the deletion is visible immediately.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deleteChunks(Long documentId) {
        chunkRepository.deleteByDocumentId(documentId);
    }

    /**
     * Embeds and batch-saves all chunks in a single atomic transaction.
     * Re-fetches the KnowledgeDocument inside this transaction to prevent
     * detached-entity exceptions.
     *
     * @return number of chunks persisted
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int saveChunks(Long documentId, List<ChunkingService.Chunk> chunks) {
        if (chunks.isEmpty()) {
            throw new IllegalStateException("No chunks were generated for document " + documentId + ".");
        }

        KnowledgeDocument doc = docRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Document " + documentId + " not found during chunk persistence"));

        List<DocumentChunk> entities = new ArrayList<>(chunks.size());
        for (ChunkingService.Chunk c : chunks) {
            DocumentChunk entity = new DocumentChunk();
            entity.setDocument(doc);
            entity.setChunkIndex(c.index());
            entity.setContent(c.text());
            entity.setPageNumber(c.approximatePage());

            List<Float> embedding = embeddingService.embed(c.text());
            if (embedding.isEmpty()) {
                throw new IllegalStateException(
                        "Embedding generation returned no vector for document " + documentId
                                + ", chunk " + c.index() + ".");
            }
            entity.setEmbeddingJson(embeddingService.toJson(embedding));
            entities.add(entity);
        }
        chunkRepository.saveAll(entities);
        log.info("Persisted {} chunks for document {}", entities.size(), documentId);
        return entities.size();
    }
}
