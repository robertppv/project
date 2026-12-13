package com.catalog.write.service;

import com.catalog.write.domain.PendingImage;
import com.catalog.write.domain.Product;
import com.catalog.write.domain.ProductPropertyValue;
import com.catalog.write.dto.ProductDto;
import com.catalog.write.event.EventPublisher;
import com.catalog.write.repository.ProductRepository;
import com.catalog.write.security.Caller;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final EventPublisher eventPublisher;

    private final ImageStorageService imageStorageService;
    private final PropertyValueService propertyValueService;

    public ProductService(ProductRepository productRepository, EventPublisher eventPublisher,
                          ImageStorageService imageStorageService, PropertyValueService propertyValueService) {
        this.productRepository = productRepository;
        this.eventPublisher = eventPublisher;
        this.imageStorageService = imageStorageService;
        this.propertyValueService = propertyValueService;
    }

    /** Stored property values of a product (the caller must be allowed to see the product). */
    public List<ProductPropertyValue> propertyValues(Long id, Caller caller) {
        return propertyValueService.valuesOf(findById(id, caller).getId());
    }

    /** The products of the caller's own organization (this holds for the main organization too). */
    public List<Product> findAll(Caller caller) {
        return caller.orgId() == null ? List.of() : productRepository.findByOrganizationIdOrderByIdAsc(caller.orgId());
    }

    /** Products of other organizations are reported as not found, so their existence is not revealed. */
    public Product findById(Long id, Caller caller) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id));
        if (!caller.canAccessOrg(product.getOrganizationId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id);
        }
        return product;
    }

    @Transactional
    public Product create(ProductDto dto, Caller caller) {
        if (caller.orgId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account does not belong to an organization");
        }
        Product product = new Product();
        apply(product, dto);
        product.setOrganizationId(caller.orgId());
        Product saved = productRepository.save(product);
        propertyValueService.replace(saved, dto.getPropertyValues());
        eventPublisher.publishCreated(saved);
        return saved;
    }

    @Transactional
    public Product update(Long id, ProductDto dto, Caller caller) {
        Product product = findById(id, caller);
        apply(product, dto);
        Product saved = productRepository.save(product);
        // Same transaction: if a value is invalid, the product changes are rolled back too.
        propertyValueService.replace(saved, dto.getPropertyValues());
        eventPublisher.publishUpdated(saved);
        return saved;
    }

    /**
     * Replaces the product's picture. The new file belongs to the product's organization.
     * The previous image file is left in place (other products may still reference it).
     */
    @Transactional
    public Product changeImage(Long id, MultipartFile file, Caller caller) {
        Product product = findById(id, caller);
        PendingImage image = imageStorageService.storeProductImage(file, product.getOrganizationId());
        product.setImageUrl("/api/images/" + image.getId() + "/content");
        Product saved = productRepository.save(product);
        eventPublisher.publishUpdated(saved);
        return saved;
    }

    @Transactional
    public void delete(Long id, Caller caller) {
        Product product = findById(id, caller);
        propertyValueService.deleteForProduct(product.getId());
        productRepository.delete(product);
        // Tell the read model to drop it too (otherwise the catalog would keep showing the product).
        eventPublisher.publishDeleted(product);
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
