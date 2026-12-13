package com.catalog.write.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Set;

public class CategoryDto {

    private Long id;

    @NotBlank
    private String name;

    private String description;

    /** Properties assigned to the category. When null on update, the current assignment is kept. */
    private Set<Long> propertyIds;

    public Set<Long> getPropertyIds() {
        return propertyIds;
    }

    public void setPropertyIds(Set<Long> propertyIds) {
        this.propertyIds = propertyIds;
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
