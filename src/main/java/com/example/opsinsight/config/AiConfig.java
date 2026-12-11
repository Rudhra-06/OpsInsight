package com.example.opsinsight.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Value("${ai.api.key:}")
    private String apiKey;

    @Value("${ai.chat.model:gemini-2.0-flash}")
    private String chatModel;

    public String getApiKey()    { return apiKey; }
    public String getChatModel() { return chatModel; }
    public boolean isConfigured(){ return apiKey != null && !apiKey.isBlank(); }
}
