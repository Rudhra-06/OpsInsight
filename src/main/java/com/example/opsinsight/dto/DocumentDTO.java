package com.example.opsinsight.dto;

import com.example.opsinsight.entity.KnowledgeDocument.DocumentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class DocumentDTO {

    private Long id;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private DocumentStatus status;
    private String statusMessage;
    private Integer chunkCount;
    private LocalDateTime uploadedAt;
    private LocalDateTime processedAt;
}
