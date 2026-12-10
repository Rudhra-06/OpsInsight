package com.example.opsinsight.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
public class ChatRequestDTO {

    /** The user's question */
    private String question;

    /** Browser-generated session UUID for conversation history */
    private String sessionId;
}
