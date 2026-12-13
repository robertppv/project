package com.catalog.write.service;

import com.catalog.write.domain.Product;
import com.catalog.write.dto.ProductDto;
import com.catalog.write.event.EventPublisher;
import com.catalog.write.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final EventPublisher eventPublisher;

    public ProductService(ProductRepository productRepository, EventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id));
    }

    @Transactional
    public Product create(ProductDto dto) {
        Product product = new Product();
        apply(product, dto);
        Product saved = productRepository.save(product);
        eventPublisher.publishCreated(saved);
        return saved;
    }

    @Transactional
    public Product update(Long id, ProductDto dto) {
        Product product = findById(id);
        apply(product, dto);
        Product saved = productRepository.save(product);
        eventPublisher.publishUpdated(saved);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id);
        }
        productRepository.deleteById(id);
    }

    /**
     * Saves a product without publishing (used internally by batch flows that publish separately).
     */
    @Transactional
    public Product save(Product product, boolean created) {
        Product saved = productRepository.save(product);
        if (created) {
            eventPublisher.publishCreated(saved);
        } else {
            eventPublisher.publishUpdated(saved);
        }
        return saved;
    }

    private void apply(Product product, ProductDto dto) {
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setPrice(dto.getPrice());
        product.setStockQuantity(dto.getStockQuantity());
        product.setCategoryId(dto.getCategoryId());
        product.setImageUrl(dto.getImageUrl());
    }
}
