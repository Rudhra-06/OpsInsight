package com.example.opsinsight.controller;

import com.example.opsinsight.dto.ChatRequestDTO;
import com.example.opsinsight.dto.ChatResponseDTO;
import com.example.opsinsight.entity.Conversation;
import com.example.opsinsight.service.rag.RagOrchestrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API for the RAG chat interface.
 * Base path: /api/rag
 */
@RestController
@RequestMapping("/api/rag")
@CrossOrigin(origins = "*")
public class RagChatController {

    private static final Logger log = LoggerFactory.getLogger(RagChatController.class);

    private final RagOrchestrationService orchestrationService;

    public RagChatController(RagOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    /**
     * POST /api/rag/chat
     * Body: { "question": "...", "sessionId": "..." }
     * Returns an AI-generated answer with source citations.
     */
    @PostMapping("/chat")
    public ResponseEntity<?> chat(@RequestBody ChatRequestDTO request) {
        try {
            ChatResponseDTO response = orchestrationService.answer(request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Chat error: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "An error occurred while processing your question."));
        }
    }

    /**
     * GET /api/rag/history/{sessionId}
     * Returns the conversation history for the given session.
     */
    @GetMapping("/history/{sessionId}")
    public ResponseEntity<List<Conversation>> getHistory(@PathVariable String sessionId) {
        return ResponseEntity.ok(orchestrationService.getHistory(sessionId));
    }

    /**
     * DELETE /api/rag/history/{sessionId}
     * Clears all conversation turns for the given session.
     */
    @DeleteMapping("/history/{sessionId}")
    public ResponseEntity<Void> clearHistory(@PathVariable String sessionId) {
        orchestrationService.clearSession(sessionId);
        return ResponseEntity.noContent().build();
    }
}
