package com.catalog.agent.vision;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Vision analyzer backed by the Google Gemini generateContent API.
 */
public class GeminiVisionAnalyzer implements VisionAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(GeminiVisionAnalyzer.class);

    private static final String BASE =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    private static final String PROMPT = """
            You are a product cataloging assistant. Look at the image and respond with ONLY a compact JSON object,
            no markdown, with exactly these keys:
            {"detectedObject": string, "productName": string, "description": string, "estimatedPrice": number}
            estimatedPrice is a realistic retail price in USD as a plain number.
            """;

    private final RestClient restClient;
    private final String apiKey;
    private final ObjectMapper mapper = new ObjectMapper();

    public GeminiVisionAnalyzer(String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.builder().baseUrl(BASE).build();
    }

    @Override
    public VisionAnalysis analyze(byte[] imageBytes, String fileName) {
        String base64 = Base64.getEncoder().encodeToString(imageBytes);

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of(
                        "parts", List.of(
                                Map.of("text", PROMPT),
                                Map.of("inline_data", Map.of(
                                        "mime_type", VisionJson.mimeType(imageBytes),
                                        "data", base64))
                        )
                ))
        );

        String response = restClient.post()
                .uri(uriBuilder -> uriBuilder.queryParam("key", apiKey).build())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        return parse(response, fileName);
    }

    private VisionAnalysis parse(String response, String fileName) {
        try {
            JsonNode root = mapper.readTree(response);
            String content = root.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text").asText();
            JsonNode json = mapper.readTree(VisionJson.extractJson(content));
            return new VisionAnalysis(
                    json.path("detectedObject").asText("product"),
                    json.path("productName").asText("Detected product"),
                    json.path("description").asText(""),
                    json.path("estimatedPrice").asDouble(0.0));
        } catch (Exception e) {
            log.warn("[gemini] failed to parse vision response for '{}': {}", fileName, e.getMessage());
            return new VisionAnalysis("product", "Detected product",
                    "Could not parse vision response.", 0.0);
        }
    }
}
