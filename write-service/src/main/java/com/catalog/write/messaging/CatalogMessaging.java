package com.catalog.write.messaging;

/**
 * Shared RabbitMQ topology names used by the catalog system.
 * The write-service publishes to the exchange; the read-export-service binds a queue to it.
 */
public final class CatalogMessaging {

    private CatalogMessaging() {
    }

    /** Topic exchange that carries all product domain events. */
    public static final String EXCHANGE = "catalog.exchange";

    /** Routing key for product created events. */
    public static final String RK_PRODUCT_CREATED = "product.created";

    /** Routing key for product updated events. */
    public static final String RK_PRODUCT_UPDATED = "product.updated";

    /** Routing key for product deleted events. */
    public static final String RK_PRODUCT_DELETED = "product.deleted";
}
