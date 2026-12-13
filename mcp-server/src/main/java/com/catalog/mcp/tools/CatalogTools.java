package com.catalog.mcp.tools;

import com.catalog.mcp.client.WriteServiceClient;
import com.catalog.mcp.client.dto.CategoryDto;
import com.catalog.mcp.client.dto.CreateDraftRequest;
import com.catalog.mcp.client.dto.DraftResponse;
import com.catalog.mcp.client.dto.PendingImageDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * The three MCP tools exposed by this server. Each delegates to the write-service.
 */
@Component
public class CatalogTools {

    private static final Logger log = LoggerFactory.getLogger(CatalogTools.class);

    private final WriteServiceClient client;

    public CatalogTools(WriteServiceClient client) {
        this.client = client;
    }

    public record PendingImage(Long id, String fileName, String storagePath, String url) {
    }

    public record CategoryMatch(Long id, String name, boolean found, String message) {
    }

    public record ProposalResult(Long draftId, String status, String message) {
    }

    @Tool(name = "get_pending_images",
            description = "Return the list of unprocessed (PENDING) product images waiting for AI analysis, "
                    + "each with its id, file name, storage path and a content URL.")
    public List<PendingImage> getPendingImages() {
        List<PendingImageDto> images = client.getPendingImages();
        log.info("get_pending_images -> {} image(s)", images == null ? 0 : images.size());
        if (images == null) {
            return List.of();
        }
        return images.stream()
                .map(i -> new PendingImage(
                        i.id(),
                        i.fileName(),
                        i.storagePath(),
                        "/api/internal/images/" + i.id() + "/content"))
                .toList();
    }

    @Tool(name = "check_category",
            description = "Given a detected object label, return the id and name of the best matching existing "
                    + "category from the catalog. If nothing matches well, found is false.")
    public CategoryMatch checkCategory(
            @ToolParam(description = "The object/label detected in the image, e.g. 'laptop' or 't-shirt'")
            String detectedObject) {
        List<CategoryDto> categories = client.getCategories();
        if (categories == null || categories.isEmpty()) {
            return new CategoryMatch(null, null, false, "No categories exist in the catalog.");
        }
        String query = detectedObject == null ? "" : detectedObject.trim().toLowerCase();

        CategoryDto best = null;
        int bestScore = Integer.MIN_VALUE;
        for (CategoryDto c : categories) {
            int score = score(query, c);
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }

        if (best == null || bestScore <= 0) {
            CategoryDto fallback = categories.get(0);
            return new CategoryMatch(fallback.id(), fallback.name(), false,
                    "No confident match for '" + detectedObject + "'; returning first category as fallback.");
        }
        return new CategoryMatch(best.id(), best.name(), true,
                "Matched '" + detectedObject + "' to category '" + best.name() + "'.");
    }

    @Tool(name = "propose_new_product",
            description = "Submit a proposal to the catalog to create a PENDING product draft (never saved directly "
                    + "to the official catalog). Returns the created draft id and status.")
    public ProposalResult proposeNewProduct(
            @ToolParam(description = "Proposed product name") String name,
            @ToolParam(description = "Proposed product description") String description,
            @ToolParam(description = "Estimated price as a number") double estimatedPrice,
            @ToolParam(description = "Category id obtained from check_category") long categoryId,
            @ToolParam(description = "Image id obtained from get_pending_images") long imageId) {

        CreateDraftRequest request = new CreateDraftRequest(
                name,
                description,
                BigDecimal.valueOf(estimatedPrice),
                categoryId,
                imageId);
        DraftResponse draft = client.createDraft(request);
        log.info("propose_new_product -> draft id={} status={}", draft.id(), draft.status());
        return new ProposalResult(draft.id(), draft.status(),
                "Draft created and awaiting human approval.");
    }

    /**
     * Scores how well a detected object matches a category. Higher is better.
     */
    private int score(String query, CategoryDto category) {
        if (query.isEmpty()) {
            return 0;
        }
        String name = category.name() == null ? "" : category.name().toLowerCase();
        String desc = category.description() == null ? "" : category.description().toLowerCase();

        if (name.equals(query)) {
            return 100;
        }
        int score = 0;
        if (name.contains(query) || query.contains(name)) {
            score += 50;
        }
        // token overlap between the query and the category name/description
        for (String token : query.split("[^a-z0-9]+")) {
            if (token.isBlank()) {
                continue;
            }
            if (name.contains(token)) {
                score += 20;
            }
            if (desc.contains(token)) {
                score += 10;
            }
        }
        return score;
    }
}
