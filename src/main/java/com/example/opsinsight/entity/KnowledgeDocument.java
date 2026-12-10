package com.example.opsinsight.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Persists metadata about an uploaded document.
 * The raw file is stored on disk; only metadata and extracted text live here.
 */
@Entity
@Table(name = "knowledge_documents")
@Getter @Setter @NoArgsConstructor
public class KnowledgeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Original filename as uploaded by the user */
    @Column(nullable = false, length = 500)
    private String originalFileName;

    /** Sanitized storage filename (UUID-based) */
    @Column(nullable = false, length = 500)
    private String storedFileName;

    /** MIME type / content type */
    @Column(nullable = false, length = 100)
    private String contentType;

    /** File size in bytes */
    @Column(nullable = false)
    private Long fileSize;

    /** Processing status */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DocumentStatus status = DocumentStatus.PENDING;

    /** Human-readable status message (errors, progress notes) */
    @Column(length = 1000)
    private String statusMessage;

    /** Number of chunks generated from this document */
    @Column(nullable = false)
    private Integer chunkCount = 0;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    private LocalDateTime processedAt;

    @PrePersist
    void prePersist() {
        this.uploadedAt = LocalDateTime.now();
    }

    public enum DocumentStatus {
        PENDING, PROCESSING, READY, FAILED
    }
}
