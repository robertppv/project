package com.catalog.agent.vision;

/**
 * Structured result returned by a Vision LLM for a single product image.
 */
public record VisionAnalysis(
        String detectedObject,
        String productName,
        String description,
        double estimatedPrice
) {
}
