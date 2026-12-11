package com.example.opsinsight.controller;

import com.example.opsinsight.config.AiConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Stateless AI answer endpoint.
 * Accepts question + pre-retrieved chunks from the browser, calls Gemini,
 * returns the answer. No database interaction.
 */
@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "*")
public class AiAnswerController {

    private static final Logger log = LoggerFactory.getLogger(AiAnswerController.class);

    private static final String SYSTEM_PROMPT =
            "You are OpsInsight Knowledge Assistant. Answer questions strictly based on the " +
            "provided document excerpts.\n\n" +
            "Rules:\n" +
            "1. Answer ONLY using information present in the provided excerpts.\n" +
            "2. If the excerpts do not contain sufficient information, say exactly: " +
            "\"I could not find enough information in the uploaded documents to answer this question.\"\n" +
            "3. Never fabricate facts, figures, names, or citations.\n" +
            "4. Be concise and professional.\n" +
            "5. Mention the document name naturally when referencing information.";

    // Gemini generateContent REST endpoint template
    private static final String GEMINI_URL_TEMPLATE =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s";

    private final AiConfig aiConfig;
    private final RestClient restClient;

    public AiAnswerController(AiConfig aiConfig) {
        this.aiConfig = aiConfig;
        this.restClient = RestClient.create();
    }

    /**
     * POST /api/ai/answer
     * Body: { question, chunks: [{text, documentName, pageNumber}] }
     */
    @PostMapping("/answer")
    public ResponseEntity<?> answer(@RequestBody AiAnswerRequest request) {
        if (request.question() == null || request.question().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Question cannot be blank."));
        }
        if (!aiConfig.isConfigured()) {
            return ResponseEntity.status(503).body(Map.of(
                    "error", "AI API key is not configured. Set the GEMINI_API_KEY environment variable."));
        }

        String context = buildContext(request.chunks());
        String userMessage = "Document excerpts:\n\n" + context + "\n\n---\n\nQuestion: " + request.question();
        String fullPrompt = SYSTEM_PROMPT + "\n\n" + userMessage;

        String url = String.format(GEMINI_URL_TEMPLATE, aiConfig.getChatModel(), aiConfig.getApiKey());

        // Gemini generateContent request body
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", fullPrompt)))
                ),
                "generationConfig", Map.of("maxOutputTokens", 1024)
        );

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            String answer = extractAnswer(response);
            return ResponseEntity.ok(Map.of("answer", answer));

        } catch (HttpClientErrorException e) {
            int status = e.getStatusCode().value();
            String body = e.getResponseBodyAsString();
            log.error("Gemini API client error {}: {}", status, body);
            if (status == 400) {
                return ResponseEntity.status(400).body(Map.of("error", "Invalid request to Gemini API. Check the model name and request format."));
            }
            if (status == 401 || status == 403) {
                return ResponseEntity.status(503).body(Map.of("error", "Gemini API authentication failed. Check your GEMINI_API_KEY."));
            }
            if (status == 404) {
                return ResponseEntity.status(503).body(Map.of("error",
                        "Gemini model '" + aiConfig.getChatModel() + "' was not found. Check the AI_CHAT_MODEL environment variable."));
            }
            if (status == 429) {
                return ResponseEntity.status(429).body(Map.of("error", "Gemini API quota exceeded. Please try again later."));
            }
            return ResponseEntity.status(502).body(Map.of("error", "Gemini API returned an error (HTTP " + status + ")."));

        } catch (HttpServerErrorException e) {
            log.error("Gemini API server error {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString());
            return ResponseEntity.status(502).body(Map.of("error", "Gemini API is temporarily unavailable. Please try again."));

        } catch (ResourceAccessException e) {
            log.error("Gemini API network error: {}", e.getMessage());
            return ResponseEntity.status(504).body(Map.of("error", "Could not reach the Gemini API. Check your network connection."));

        } catch (Exception e) {
            log.error("AI answer failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "AI generation failed: " + e.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    private String extractAnswer(Map<String, Object> response) {
        if (response == null) {
            throw new IllegalStateException("Gemini returned a null response.");
        }
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
        if (candidates == null || candidates.isEmpty()) {
            // Check for promptFeedback block reason
            Map<String, Object> feedback = (Map<String, Object>) response.get("promptFeedback");
            if (feedback != null && feedback.get("blockReason") != null) {
                throw new IllegalStateException("Gemini blocked the request: " + feedback.get("blockReason"));
            }
            throw new IllegalStateException("Gemini returned no candidates.");
        }
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        if (content == null) {
            throw new IllegalStateException("Gemini candidate has no content.");
        }
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
        if (parts == null || parts.isEmpty()) {
            throw new IllegalStateException("Gemini content has no parts.");
        }
        String text = (String) parts.get(0).get("text");
        if (text == null || text.isBlank()) {
            throw new IllegalStateException("Gemini returned an empty text response.");
        }
        return text;
    }

    private String buildContext(List<ChunkRef> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return "(No relevant document excerpts found.)";
        }
        StringBuilder sb = new StringBuilder();
        for (ChunkRef c : chunks) {
            sb.append("[").append(c.documentName());
            if (c.pageNumber() != null) sb.append(", p.").append(c.pageNumber());
            sb.append("]\n").append(c.text()).append("\n\n---\n\n");
        }
        return sb.toString().trim();
    }

    public record ChunkRef(String text, String documentName, Integer pageNumber) {}

    public record AiAnswerRequest(String question, List<ChunkRef> chunks) {}
}
