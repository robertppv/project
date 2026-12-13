package com.catalog.mcp.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DraftResponse(
        Long id,
        String proposedName,
        String proposedDescription,
        BigDecimal proposedPrice,
        Long categoryId,
        Long imageId,
        String status
) {
}
