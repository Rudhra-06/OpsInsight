package com.example.opsinsight.controller;

import com.example.opsinsight.config.AiConfig;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AiAnswerController.class)
class AiAnswerControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AiConfig aiConfig;

    // Instantiate directly — not a bean in @WebMvcTest slice
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void rejectsBlankQuestion() throws Exception {
        var body = new AiAnswerController.AiAnswerRequest("  ", List.of());
        mockMvc.perform(post("/api/ai/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Question cannot be blank."));
    }

    @Test
    void returns503WhenApiKeyNotConfigured() throws Exception {
        Mockito.when(aiConfig.isConfigured()).thenReturn(false);
        var body = new AiAnswerController.AiAnswerRequest("What is this?", List.of());
        mockMvc.perform(post("/api/ai/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").exists());
    }
}
