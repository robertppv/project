package com.catalog.agent;

import com.catalog.agent.mcp.ImageFetchClient;
import com.catalog.agent.mcp.McpToolClient;
import com.catalog.agent.vision.VisionAnalysis;
import com.catalog.agent.vision.VisionAnalyzer;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Background worker (NOT a chatbot). On a fixed schedule it:
 *   1. asks the MCP server for pending images,
 *   2. runs each image through a Vision LLM,
 *   3. resolves a category via the MCP check_category tool,
 *   4. proposes a new product draft via the MCP propose_new_product tool.
 */
@Component
public class VisionAgentScheduler {

    private static final Logger log = LoggerFactory.getLogger(VisionAgentScheduler.class);

    private final McpToolClient mcp;
    private final ImageFetchClient imageFetchClient;
    private final VisionAnalyzer visionAnalyzer;

    public VisionAgentScheduler(McpToolClient mcp,
                                ImageFetchClient imageFetchClient,
                                VisionAnalyzer visionAnalyzer) {
        this.mcp = mcp;
        this.imageFetchClient = imageFetchClient;
        this.visionAnalyzer = visionAnalyzer;
    }

    @Scheduled(fixedDelayString = "${ai.schedule-ms:30000}", initialDelay = 10000)
    public void run() {
        try {
            process();
        } catch (Exception e) {
            log.warn("Vision agent cycle failed: {}", e.getMessage());
        }
    }

    private void process() {
        JsonNode pending = mcp.callTool("get_pending_images", Map.of());
        if (pending == null || !pending.isArray() || pending.isEmpty()) {
            log.debug("No pending images.");
            return;
        }
        log.info("Found {} pending image(s) to analyze.", pending.size());

        for (JsonNode image : pending) {
            long imageId = image.path("id").asLong();
            String fileName = image.path("fileName").asText("image");
            String url = image.path("url").asText(null);
            if (url == null) {
                log.warn("Image {} has no content url; skipping.", imageId);
                continue;
            }
            try {
                handleImage(imageId, fileName, url);
            } catch (Exception e) {
                log.warn("Failed to process image id={} ({}): {}", imageId, fileName, e.getMessage());
            }
        }
    }

    private void handleImage(long imageId, String fileName, String contentUrl) {
        byte[] bytes = imageFetchClient.fetch(contentUrl);
        VisionAnalysis analysis = visionAnalyzer.analyze(bytes, fileName);
        log.info("Image id={} analyzed -> object='{}' name='{}' price={}",
                imageId, analysis.detectedObject(), analysis.productName(), analysis.estimatedPrice());

        JsonNode match = mcp.callTool("check_category",
                Map.of("detectedObject", analysis.detectedObject()));
        long categoryId = match.path("id").asLong(0);
        if (categoryId <= 0) {
            log.warn("No category id resolved for object '{}'; skipping image id={}.",
                    analysis.detectedObject(), imageId);
            return;
        }

        // Ordered map to keep a predictable argument order in logs.
        Map<String, Object> args = new LinkedHashMap<>();
        args.put("name", analysis.productName());
        args.put("description", analysis.description());
        args.put("estimatedPrice", analysis.estimatedPrice());
        args.put("categoryId", categoryId);
        args.put("imageId", imageId);

        JsonNode proposal = mcp.callTool("propose_new_product", args);
        log.info("Proposed draft for image id={} -> {}", imageId, proposal);
    }
}
