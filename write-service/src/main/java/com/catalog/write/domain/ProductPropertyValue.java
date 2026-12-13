package com.catalog.write.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** The value a product has for one property (stored as text; validated against the property's type). */
@Entity
@Table(name = "product_property_values",
        uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "property_id"}))
public class ProductPropertyValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "property_id", nullable = false)
    private Long propertyId;

    @Column(name = "prop_value", nullable = false, length = 500)
    private String value;

    public ProductPropertyValue() {
    }

    public ProductPropertyValue(Long productId, Long propertyId, String value) {
        this.productId = productId;
        this.propertyId = propertyId;
        this.value = value;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
