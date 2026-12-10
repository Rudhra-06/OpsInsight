package com.example.opsinsight.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * A single turn (question + answer) in a RAG conversation session.
 */
@Entity
@Table(name = "rag_conversations", indexes = { @Index(name = "idx_conv_session", columnList = "session_id") })
@Getter
@Setter
@NoArgsConstructor
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Client-generated session identifier (UUID from the browser) */
    @Column(nullable = false, length = 100)
    private String sessionId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(columnDefinition = "MEDIUMTEXT")
    private String answer;

    /**
     * JSON array of source references: [{docId, fileName, chunkIndex, pageNumber}]
     */
    @Column(columnDefinition = "TEXT")
    private String sourcesJson;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
