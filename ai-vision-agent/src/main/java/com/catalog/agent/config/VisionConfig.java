package com.catalog.agent.config;

import com.catalog.agent.vision.GeminiVisionAnalyzer;
import com.catalog.agent.vision.MockVisionAnalyzer;
import com.catalog.agent.vision.OpenAiVisionAnalyzer;
import com.catalog.agent.vision.VisionAnalyzer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VisionConfig {

    private static final Logger log = LoggerFactory.getLogger(VisionConfig.class);

    @Bean
    public VisionAnalyzer visionAnalyzer(@Value("${ai.provider:mock}") String provider,
                                         @Value("${ai.api-key:}") String apiKey) {
        String normalized = provider == null ? "mock" : provider.trim().toLowerCase();
        boolean hasKey = apiKey != null && !apiKey.isBlank();

        if (!hasKey && !"mock".equals(normalized)) {
            log.warn("AI_PROVIDER='{}' but AI_API_KEY is empty; falling back to mock analyzer.", provider);
            return new MockVisionAnalyzer();
        }

        return switch (normalized) {
            case "openai" -> {
                log.info("Using OpenAI vision analyzer.");
                yield new OpenAiVisionAnalyzer(apiKey);
            }
            case "gemini" -> {
                log.info("Using Gemini vision analyzer.");
                yield new GeminiVisionAnalyzer(apiKey);
            }
            default -> {
                log.info("Using mock vision analyzer (no external API calls).");
                yield new MockVisionAnalyzer();
            }
        };
    }
}
