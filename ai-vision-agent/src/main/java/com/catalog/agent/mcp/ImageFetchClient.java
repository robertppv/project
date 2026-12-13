package com.catalog.agent.mcp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Downloads raw image bytes from the write-service, given a content path returned by the MCP tool.
 */
@Component
public class ImageFetchClient {

    private final RestClient restClient;

    public ImageFetchClient(@Value("${write-service.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public byte[] fetch(String contentPath) {
        return restClient.get()
                .uri(contentPath)
                .retrieve()
                .body(byte[].class);
    }
}
