package com.catalog.read.messaging;

public final class CatalogMessaging {

    private CatalogMessaging() {
    }

    public static final String EXCHANGE = "catalog.exchange";
    public static final String QUEUE = "catalog.read.product-events";
    public static final String RK_PRODUCT_PATTERN = "product.*";
}
