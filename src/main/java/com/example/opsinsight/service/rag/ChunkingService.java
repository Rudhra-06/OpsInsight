package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits a cleaned document text into overlapping chunks suitable for
 * embedding.
 * Uses a character-level sliding window with sentence-boundary preference.
 */
@Service
public class ChunkingService {

    private final RagConfig ragConfig;

    public ChunkingService(RagConfig ragConfig) {
        this.ragConfig = ragConfig;
    }

    public record Chunk(int index, String text, int approximatePage) {
    }

    /**
     * Chunk the given text using the configured chunk size and overlap.
     *
     * @param text cleaned document text
     * @return ordered list of chunks (never empty for non-blank text)
     */
    public List<Chunk> chunk(String text) {
        int size = ragConfig.getChunkSize();
        int overlap = ragConfig.getChunkOverlap();

        if (size <= 0) {
            throw new IllegalStateException("RAG chunk size must be greater than zero.");
        }
        overlap = Math.max(0, Math.min(overlap, size - 1));

        List<Chunk> chunks = new ArrayList<>();
        if (text == null || text.isBlank())
            return chunks;

        int start = 0;
        int index = 0;
        final int charsPerPage = 2000;

        while (start < text.length()) {
            int end = Math.min(start + size, text.length());

            // Try to snap to a sentence boundary (period, newline) within tolerance
            if (end < text.length()) {
                int searchStart = Math.max(end - 100, start + 1);
                int lastBreak = -1;
                for (int i = end - 1; i >= searchStart; i--) {
                    char c = text.charAt(i);
                    if (c == '\n' || c == '.' || c == '?' || c == '!') {
                        lastBreak = i + 1;
                        break;
                    }
                }
                if (lastBreak > start) {
                    end = lastBreak;
                }
            }

            String chunkText = text.substring(start, end).strip();
            if (!chunkText.isBlank()) {
                int approxPage = (start / charsPerPage) + 1;
                chunks.add(new Chunk(index++, chunkText, approxPage));
            }

            if (end == text.length()) {
                break;
            }

            // Advance start: overlap must not cause start to stay at or before its current
            // value
            int nextStart = end - overlap;
            if (nextStart <= start) {
                // Force forward progress: move at least 1 char past start
                nextStart = start + 1;
            }
            start = nextStart;
        }

        return chunks;
    }
}
