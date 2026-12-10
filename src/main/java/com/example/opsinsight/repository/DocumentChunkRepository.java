package com.example.opsinsight.repository;

import com.example.opsinsight.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    List<DocumentChunk> findByDocumentIdOrderByChunkIndex(Long documentId);

    /** Returns all chunks whose embedding has been generated (non-null). */
    List<DocumentChunk> findByEmbeddingJsonIsNotNull();

    /**
     * Bulk-delete all chunks for a document.
     * Requires @Modifying so Spring Data executes a DELETE query rather than
     * loading every entity first.
     */
    @Modifying
    @Query("DELETE FROM DocumentChunk c WHERE c.document.id = :documentId")
    void deleteByDocumentId(@Param("documentId") Long documentId);

    int countByDocumentId(Long documentId);
}
