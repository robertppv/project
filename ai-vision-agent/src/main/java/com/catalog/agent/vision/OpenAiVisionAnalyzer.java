package com.catalog.agent.vision;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.Map;

/**
 * Vision analyzer backed by the OpenAI Chat Completions API (gpt-4o-mini vision).
 */
public class OpenAiVisionAnalyzer implements VisionAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(OpenAiVisionAnalyzer.class);

    private static final String ENDPOINT = "https://api.openai.com/v1/chat/completions";
    private static final String MODEL = "gpt-4o-mini";

    private static final String PROMPT = """
            You are a product cataloging assistant. Look at the image and respond with ONLY a compact JSON object,
            no markdown, with exactly these keys:
            {"detectedObject": string, "productName": string, "description": string, "estimatedPrice": number}
            estimatedPrice is a realistic retail price in USD as a plain number.
            """;

    private final RestClient restClient;
    private final String apiKey;
    private final ObjectMapper mapper = new ObjectMapper();

    public OpenAiVisionAnalyzer(String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.builder().baseUrl(ENDPOINT).build();
    }

    @Override
    public VisionAnalysis analyze(byte[] imageBytes, String fileName) {
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        String dataUrl = "data:" + VisionJson.mimeType(imageBytes) + ";base64," + base64;

        Map<String, Object> body = Map.of(
                "model", MODEL,
                "messages", new Object[]{
                        Map.of("role", "user", "content", new Object[]{
                                Map.of("type", "text", "text", PROMPT),
                                Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))
                        })
                },
                "max_tokens", 300,
                "temperature", 0.2
        );

        String response = restClient.post()
                .uri("")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        return parse(response, fileName);
    }

    private VisionAnalysis parse(String response, String fileName) {
        try {
            JsonNode root = mapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            JsonNode json = mapper.readTree(VisionJson.extractJson(content));
            return new VisionAnalysis(
                    json.path("detectedObject").asText("product"),
                    json.path("productName").asText("Detected product"),
                    json.path("description").asText(""),
                    json.path("estimatedPrice").asDouble(0.0));
        } catch (Exception e) {
            log.warn("[openai] failed to parse vision response for '{}': {}", fileName, e.getMessage());
            return new VisionAnalysis("product", "Detected product",
                    "Could not parse vision response.", 0.0);
        }
    }
}
