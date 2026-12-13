package com.catalog.agent.vision;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;

/**
 * Deterministic offline analyzer. Lets the full pipeline run without an external API key.
 * It derives a plausible object/name/price from the file name and image size.
 */
public class MockVisionAnalyzer implements VisionAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(MockVisionAnalyzer.class);

    private static final List<String> KNOWN_OBJECTS = List.of(
            "laptop", "phone", "camera", "headphones", "t-shirt", "shoes",
            "book", "chair", "lamp", "ball", "toy", "coffee");

    @Override
    public VisionAnalysis analyze(byte[] imageBytes, String fileName) {
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);

        String detected = KNOWN_OBJECTS.stream()
                .filter(lower::contains)
                .findFirst()
                .orElseGet(() -> KNOWN_OBJECTS.get(Math.abs(fileNameHash(fileName)) % KNOWN_OBJECTS.size()));

        int sizeKb = (imageBytes == null ? 0 : imageBytes.length) / 1024;
        double price = 9.99 + (sizeKb % 90) + 0.5;

        String name = "Detected " + capitalize(detected);
        String description = "Auto-generated draft for a " + detected
                + " identified by the background vision agent (mock mode).";

        VisionAnalysis analysis = new VisionAnalysis(detected, name, description, round2(price));
        log.info("[mock] analyzed '{}' -> object={} price={}", fileName, detected, analysis.estimatedPrice());
        return analysis;
    }

    private int fileNameHash(String s) {
        return s == null ? 0 : s.hashCode();
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
