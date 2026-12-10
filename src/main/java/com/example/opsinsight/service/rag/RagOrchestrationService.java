package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import com.example.opsinsight.dto.ChatRequestDTO;
import com.example.opsinsight.dto.ChatResponseDTO;
import com.example.opsinsight.dto.ChatResponseDTO.SourceReference;
import com.example.opsinsight.entity.Conversation;
import com.example.opsinsight.entity.DocumentChunk;
import com.example.opsinsight.repository.ConversationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionAssistantMessageParam;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Orchestrates the full RAG pipeline:
 * Question → Embedding → Vector search → Context assembly → LLM → Answer +
 * Citations.
 */
@Service
public class RagOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(RagOrchestrationService.class);

    private static final String SYSTEM_PROMPT = "You are OpsInsight Knowledge Assistant, an AI that answers questions "
            +
            "strictly based on the provided document excerpts.\n\n" +
            "Rules:\n" +
            "1. Answer ONLY using information present in the provided excerpts.\n" +
            "2. If the excerpts do not contain sufficient information, say: " +
            "\"I could not find enough information in the uploaded documents to answer this question.\"\n" +
            "3. Never fabricate facts, figures, names, or citations.\n" +
            "4. Be concise and professional.\n" +
            "5. When referencing information, mention the document name naturally in your answer.";

    private final VectorSearchService vectorSearch;
    private final ConversationRepository conversationRepository;
    private final RagConfig ragConfig;
    private final ObjectMapper objectMapper;

    public RagOrchestrationService(VectorSearchService vectorSearch,
            ConversationRepository conversationRepository,
            RagConfig ragConfig,
            ObjectMapper objectMapper) {
        this.vectorSearch = vectorSearch;
        this.conversationRepository = conversationRepository;
        this.ragConfig = ragConfig;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ChatResponseDTO answer(ChatRequestDTO request) {
        String question = request.getQuestion();
        String sessionId = request.getSessionId();

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("Question cannot be blank.");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Session ID cannot be blank.");
        }

        // 1. Retrieve relevant chunks via vector search
        List<VectorSearchService.ScoredChunk> hits = vectorSearch.search(question);

        // 2. Build source references for the response
        List<SourceReference> sources = hits.stream()
                .map(hit -> {
                    DocumentChunk chunk = hit.chunk();
                    String excerpt = chunk.getContent().length() > 200
                            ? chunk.getContent().substring(0, 200) + "…"
                            : chunk.getContent();
                    return new SourceReference(
                            chunk.getDocument().getId(),
                            chunk.getDocument().getOriginalFileName(),
                            chunk.getChunkIndex(),
                            chunk.getPageNumber(),
                            excerpt);
                })
                .collect(Collectors.toList());

        // 3. Assemble context block injected into the prompt
        String context = hits.isEmpty()
                ? "(No relevant document excerpts found.)"
                : hits.stream()
                        .map(hit -> "[" + hit.chunk().getDocument().getOriginalFileName() + "]\n"
                                + hit.chunk().getContent())
                        .collect(Collectors.joining("\n\n---\n\n"));

        // 4. Load conversation history (last 6 turns to stay within token budgets)
        List<Conversation> history = conversationRepository
                .findBySessionIdOrderByCreatedAtAsc(sessionId);
        List<Conversation> recent = history.size() > 6
                ? history.subList(history.size() - 6, history.size())
                : history;

        // 5. Generate answer
        String answer = ragConfig.isOpenAiConfigured()
                ? callLlm(question, context, recent)
                : buildFallbackAnswer(hits, question);

        // 6. Persist the conversation turn
        Conversation turn = new Conversation();
        turn.setSessionId(sessionId);
        turn.setQuestion(question);
        turn.setAnswer(answer);
        try {
            turn.setSourcesJson(objectMapper.writeValueAsString(sources));
        } catch (Exception e) {
            log.error("Could not serialize sources for session {}: {}", sessionId, e.getMessage(), e);
            throw new IllegalStateException("Could not persist source citations.", e);
        }
        conversationRepository.save(turn);

        return new ChatResponseDTO(answer, sources, sessionId);
    }

    // ─── LLM call ────────────────────────────────────────────────────────────

    private String callLlm(String question, String context,
            List<Conversation> conversationHistory) {
        try {
            OpenAIClient client = OpenAIOkHttpClient.builder()
                    .apiKey(ragConfig.getOpenAiApiKey())
                    .build();

            // Build the full user message: context + question
            String userMessage = "Document excerpts:\n\n" + context +
                    "\n\n---\n\nQuestion: " + question;

            // Start with system prompt
            ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder()
                    .model(ragConfig.getChatModel())
                    .maxCompletionTokens(1024L)
                    .addSystemMessage(SYSTEM_PROMPT);

            // Inject prior conversation turns for follow-up support
            for (Conversation turn : conversationHistory) {
                builder.addUserMessage(turn.getQuestion());
                if (turn.getAnswer() != null) {
                    // addAssistantMessage(String) is not in 2.4.0; use addMessage with param
                    builder.addMessage(
                            ChatCompletionAssistantMessageParam.builder()
                                    .content(turn.getAnswer())
                                    .build());
                }
            }

            // Current question with context
            builder.addUserMessage(userMessage);

            ChatCompletion completion = client.chat().completions().create(builder.build());

            return completion.choices().get(0).message().content()
                    .filter(content -> !content.isBlank())
                    .orElseThrow(() -> new IllegalStateException("OpenAI returned an empty chat response."));

        } catch (Exception e) {
            log.error("LLM call failed: {}", e.getMessage(), e);
            throw new IllegalStateException("OpenAI chat completion request failed.", e);
        }
    }

    // ─── Fallback when no API key is set ─────────────────────────────────────

    private String buildFallbackAnswer(List<VectorSearchService.ScoredChunk> hits, String question) {
        if (hits.isEmpty()) {
            return "No relevant documents were found for your question. " +
                    "Please upload documents first, or configure an OpenAI API key for AI-powered answers.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("**Note:** No OpenAI API key is configured. " +
                "Here are the most relevant excerpts from your documents:\n\n");
        for (int i = 0; i < hits.size(); i++) {
            VectorSearchService.ScoredChunk hit = hits.get(i);
            sb.append("**Excerpt ").append(i + 1).append(" — ")
                    .append(hit.chunk().getDocument().getOriginalFileName())
                    .append("** (similarity: ").append(String.format("%.2f", hit.score())).append("):\n\n");
            String excerpt = hit.chunk().getContent();
            if (excerpt.length() > 500)
                excerpt = excerpt.substring(0, 500) + "…";
            sb.append(excerpt).append("\n\n");
        }
        return sb.toString();
    }

    // ─── Session management ───────────────────────────────────────────────────

    @Transactional
    public void clearSession(String sessionId) {
        conversationRepository.deleteBySessionId(sessionId);
    }

    public List<Conversation> getHistory(String sessionId) {
        return conversationRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }
}
