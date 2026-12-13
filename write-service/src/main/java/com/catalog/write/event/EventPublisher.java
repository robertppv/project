package com.catalog.write.event;

import com.catalog.write.domain.Product;
import com.catalog.write.messaging.CatalogMessaging;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishCreated(Product product) {
        publish(toEvent(ProductEvent.CREATED, product), CatalogMessaging.RK_PRODUCT_CREATED);
    }

    public void publishUpdated(Product product) {
        publish(toEvent(ProductEvent.UPDATED, product), CatalogMessaging.RK_PRODUCT_UPDATED);
    }

    public void publishDeleted(Product product) {
        publish(toEvent(ProductEvent.DELETED, product), CatalogMessaging.RK_PRODUCT_DELETED);
    }

    private void publish(ProductEvent event, String routingKey) {
        rabbitTemplate.convertAndSend(CatalogMessaging.EXCHANGE, routingKey, event);
        log.info("Published event [{}] routingKey={} productId={}", event.eventType(), routingKey, event.productId());
    }

    private ProductEvent toEvent(String type, Product p) {
        return new ProductEvent(
                type,
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getStockQuantity(),
                p.getCategoryId(),
                p.getImageUrl(),
                p.getOrganizationId()
        );
    }
}
