package com.example.opsinsight.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ChatResponseDTO {

    private String answer;
    private List<SourceReference> sources;
    private String sessionId;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class SourceReference {
        private Long documentId;
        private String fileName;
        private Integer chunkIndex;
        private Integer pageNumber;
        /** Short excerpt from the retrieved chunk for display */
        private String excerpt;
    }
}
