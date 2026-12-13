package com.catalog.read.event;

import java.math.BigDecimal;

/**
 * Event received from the write-service via the broker.
 * Must stay structurally compatible with the producer's ProductEvent.
 */
public record ProductEvent(
        String eventType,
        Long productId,
        String name,
        String description,
        BigDecimal price,
        Integer stockQuantity,
        Long categoryId,
        String imageUrl,
        Long organizationId
) {
}
