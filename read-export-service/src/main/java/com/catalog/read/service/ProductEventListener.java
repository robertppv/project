package com.catalog.read.service;

import com.catalog.read.domain.CatalogProduct;
import com.catalog.read.event.ProductEvent;
import com.catalog.read.messaging.CatalogMessaging;
import com.catalog.read.repository.CatalogProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ProductEventListener {

    private static final Logger log = LoggerFactory.getLogger(ProductEventListener.class);

    private final CatalogProductRepository repository;

    public ProductEventListener(CatalogProductRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(queues = CatalogMessaging.QUEUE)
    public void onProductEvent(ProductEvent event) {
        if (event == null || event.productId() == null) {
            log.warn("Ignoring malformed product event: {}", event);
            return;
        }
        if ("DELETED".equals(event.eventType())) {
            repository.deleteById(event.productId());
            log.info("Applied [DELETED] event to read model for productId={}", event.productId());
            return;
        }
        CatalogProduct product = repository.findById(event.productId()).orElseGet(CatalogProduct::new);
        product.setId(event.productId());
        product.setName(event.name());
        product.setDescription(event.description());
        product.setPrice(event.price());
        product.setStockQuantity(event.stockQuantity());
        product.setCategoryId(event.categoryId());
        product.setImageUrl(event.imageUrl());
        product.setOrganizationId(event.organizationId());
        repository.save(product);
        log.info("Applied [{}] event to read model for productId={}", event.eventType(), event.productId());
    }
}
