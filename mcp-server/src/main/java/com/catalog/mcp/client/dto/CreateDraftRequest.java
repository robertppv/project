package com.catalog.mcp.client.dto;

import java.math.BigDecimal;

public record CreateDraftRequest(
        String proposedName,
        String proposedDescription,
        BigDecimal proposedPrice,
        Long categoryId,
        Long imageId
) {
}
