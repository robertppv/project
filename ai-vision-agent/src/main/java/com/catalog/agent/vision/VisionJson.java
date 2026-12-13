package com.catalog.agent.vision;

/**
 * Helpers for extracting a JSON object from a possibly-noisy LLM text response.
 */
final class VisionJson {

    private VisionJson() {
    }

    /**
     * Detects the image MIME type from its magic bytes (defaults to JPEG).
     */
    static String mimeType(byte[] b) {
        if (b != null && b.length > 12) {
            if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
                return "image/png";
            }
            if (b[0] == 'G' && b[1] == 'I' && b[2] == 'F') {
                return "image/gif";
            }
            if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
                return "image/webp";
            }
        }
        return "image/jpeg";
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
