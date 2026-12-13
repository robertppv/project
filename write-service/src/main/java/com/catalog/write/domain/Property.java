package com.catalog.write.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * A product attribute that can be assigned to categories (for example "Color" or "Weight").
 * The label is what users see and can be renamed; the id is the stable identity.
 */
@Entity
@Table(name = "product_properties")
public class Property {

    /** How the value of the property is entered and validated. The type cannot change after creation. */
    public enum Type {
        TEXT,
        NUMBER,
        LIST
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String label;

    /** Nullable in the database so rows created before types existed keep working (read as TEXT). */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Type type;

    /** Allowed values, only used when the type is LIST. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "property_options", joinColumns = @JoinColumn(name = "property_id"))
    @OrderColumn(name = "position")
    @Column(name = "option_value", length = 200)
    private List<String> options = new ArrayList<>();

    public Property() {
    }

    public Property(String label, Type type, List<String> options) {
        this.label = label;
        this.type = type;
        setOptions(options);
    }

    public Long getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Type getType() {
        return type == null ? Type.TEXT : type;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options.clear();
        if (options != null) {
            this.options.addAll(options);
        }
    }
}
