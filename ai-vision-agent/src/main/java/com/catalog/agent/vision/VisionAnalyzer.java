package com.catalog.agent.vision;

/**
 * Analyzes a product image and returns a structured description.
 */
public interface VisionAnalyzer {

    /**
     * @param imageBytes raw image bytes
     * @param fileName   original file name (used as a weak hint, e.g. in mock mode)
     * @return structured analysis of the product in the image
     */
    VisionAnalysis analyze(byte[] imageBytes, String fileName);
}
