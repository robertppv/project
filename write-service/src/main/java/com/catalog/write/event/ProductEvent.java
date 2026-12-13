package com.catalog.write.event;

import java.math.BigDecimal;

/**
 * Domain event published to the message broker when a product is created or updated.
 * Consumed by the read-export-service to maintain its CQRS read model.
 */
public record ProductEvent(
        String eventType,     // CREATED | UPDATED
        Long productId,
        String name,
        String description,
        BigDecimal price,
        Integer stockQuantity,
        Long categoryId,
        String imageUrl,
        Long organizationId
) {
    public static final String CREATED = "CREATED";
    public static final String UPDATED = "UPDATED";
    public static final String DELETED = "DELETED";
}
