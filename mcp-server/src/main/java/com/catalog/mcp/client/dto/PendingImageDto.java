package com.catalog.mcp.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PendingImageDto(
        Long id,
        String fileName,
        String storagePath,
        String status
) {
}
