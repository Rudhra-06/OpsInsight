package com.example.opsinsight.service.rag;

import com.example.opsinsight.config.RagConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class ChunkingServiceTest {

    private RagConfig config;
    private ChunkingService chunkingService;

    @BeforeEach
    void setUp() {
        config = new RagConfig();
        ReflectionTestUtils.setField(config, "chunkSize", 8);
        ReflectionTestUtils.setField(config, "chunkOverlap", 2);
        chunkingService = new ChunkingService(config);
    }

    @Test
    void chunksTextShorterThanConfiguredSizeOnce() {
        List<ChunkingService.Chunk> chunks = chunkingService.chunk("abcde");

        assertEquals(1, chunks.size());
        assertEquals("abcde", chunks.get(0).text());
    }

    @Test
    void chunksTextExactlyConfiguredSizeOnce() {
        List<ChunkingService.Chunk> chunks = chunkingService.chunk("abcdefgh");

        assertEquals(1, chunks.size());
        assertEquals("abcdefgh", chunks.get(0).text());
    }

    @Test
    void overlappingChunksAdvanceWithoutRepeatingIntervals() {
        String text = "abcdefghijklmnopqrstuvwxyz0123456789";

        List<ChunkingService.Chunk> chunks = chunkingService.chunk(text);

        assertEquals(List.of("abcdefgh", "ghijklmn", "mnopqrst", "stuvwxyz", "yz012345", "456789"),
                chunks.stream().map(ChunkingService.Chunk::text).toList());
        Set<String> uniqueChunks = new HashSet<>(chunks.stream().map(ChunkingService.Chunk::text).toList());
        assertEquals(chunks.size(), uniqueChunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            assertEquals(i, chunks.get(i).index());
        }
    }

    @Test
    void returnsNoChunksForEmptyOrWhitespaceText() {
        assertEquals(List.of(), chunkingService.chunk(""));
        assertEquals(List.of(), chunkingService.chunk(" \r\n\t "));
        assertEquals(List.of(), chunkingService.chunk(null));
    }

    @Test
    void largeDocumentsCompleteWithinBoundedTime() {
        ReflectionTestUtils.setField(config, "chunkSize", 800);
        ReflectionTestUtils.setField(config, "chunkOverlap", 120);
        String text = "abcdefghijklmnopqrstuvwxyz0123456789".repeat(30_000);

        List<ChunkingService.Chunk> chunks = assertTimeoutPreemptively(
                Duration.ofSeconds(5), () -> chunkingService.chunk(text));

        assertFalse(chunks.isEmpty());
        assertEquals(chunks.size() - 1, chunks.get(chunks.size() - 1).index());
        assertEquals(1_589, chunks.size());
    }

    @Test
    void rejectsNonPositiveChunkSize() {
        ReflectionTestUtils.setField(config, "chunkSize", 0);

        assertThrows(IllegalStateException.class, () -> chunkingService.chunk("text"));
    }
}
