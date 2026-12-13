package com.catalog.write.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 1000)
    private String description;

    /** Ids of the properties products of this category have (see {@link Property}). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "category_properties", joinColumns = @JoinColumn(name = "category_id"))
    @Column(name = "property_id")
    private Set<Long> propertyIds = new HashSet<>();

    public Category() {
    }

    public Set<Long> getPropertyIds() {
        return propertyIds;
    }

    public void setPropertyIds(Set<Long> propertyIds) {
        this.propertyIds = propertyIds == null ? new HashSet<>() : new HashSet<>(propertyIds);
    }

    public Category(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
