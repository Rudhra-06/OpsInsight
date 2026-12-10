package com.example.opsinsight.repository;

import com.example.opsinsight.entity.KnowledgeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, Long> {

    Optional<KnowledgeDocument> findByOriginalFileName(String originalFileName);

    boolean existsByOriginalFileName(String originalFileName);
}
