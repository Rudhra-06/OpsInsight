package com.example.opsinsight.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One chunk of text from a KnowledgeDocument, with its embedding stored
 * as a JSON-encoded float array.  Cosine similarity is computed in-memory
 * since we reuse the existing MySQL database rather than adding a vector DB.
 */
@Entity
@Table(name = "document_chunks",
       indexes = { @Index(name = "idx_chunk_document", columnList = "document_id") })
@Getter @Setter @NoArgsConstructor
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private KnowledgeDocument document;

    /** Sequential index of this chunk within the document (0-based) */
    @Column(nullable = false)
    private Integer chunkIndex;

    /** The raw text content of this chunk */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /**
     * Embedding vector serialized as a JSON float array, e.g. "[0.12, -0.34, ...]".
     * Using MEDIUMTEXT to accommodate vectors up to ~6 000 dimensions safely.
     */
    @Column(columnDefinition = "MEDIUMTEXT")
    private String embeddingJson;

    /** Approximate page or section number for citation purposes */
    @Column
    private Integer pageNumber;
}
