package com.catalog.agent.vision;

/**
 * Helpers for extracting a JSON object from a possibly-noisy LLM text response.
 */
final class VisionJson {

    private VisionJson() {
    }

    /**
     * Returns the substring from the first '{' to the last '}', stripping any
     * markdown fences or surrounding prose the model may have added.
     */
    static String extractJson(String content) {
        if (content == null) {
            return "{}";
        }
        String cleaned = content.replace("```json", "").replace("```", "").trim();
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end >= start) {
            return cleaned.substring(start, end + 1);
        }
        return "{}";
    }
}
