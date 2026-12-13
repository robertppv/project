package com.catalog.mcp.client;

import com.catalog.mcp.client.dto.CategoryDto;
import com.catalog.mcp.client.dto.CreateDraftRequest;
import com.catalog.mcp.client.dto.DraftResponse;
import com.catalog.mcp.client.dto.PendingImageDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * HTTP client that talks to the write-service internal API.
 */
@Component
public class WriteServiceClient {

    private final RestClient restClient;

    public WriteServiceClient(@Value("${write-service.base-url}") String baseUrl,
                              @Value("${write-service.internal-key}") String internalKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Key", internalKey)
                .build();
    }

    public List<PendingImageDto> getPendingImages() {
        return restClient.get()
                .uri("/api/internal/images/pending")
                .retrieve()
                .body(new ParameterizedTypeReference<List<PendingImageDto>>() {
                });
    }

    public List<CategoryDto> getCategories() {
        return restClient.get()
                .uri("/api/internal/categories")
                .retrieve()
                .body(new ParameterizedTypeReference<List<CategoryDto>>() {
                });
    }

    public DraftResponse createDraft(CreateDraftRequest request) {
        return restClient.post()
                .uri("/api/internal/drafts")
                .body(request)
                .retrieve()
                .body(DraftResponse.class);
    }
}
