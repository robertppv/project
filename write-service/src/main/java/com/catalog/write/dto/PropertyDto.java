package com.catalog.write.dto;

import com.catalog.write.domain.Property;

import java.util.List;

/**
 * @param categoryCount number of categories the property is assigned to
 * @param valueCount    number of products that have a value stored for it
 */
public record PropertyDto(Long id, String label, String type, List<String> options,
                          long categoryCount, long valueCount) {

    public static PropertyDto from(Property p, long categoryCount, long valueCount) {
        return new PropertyDto(p.getId(), p.getLabel(), p.getType().name(), List.copyOf(p.getOptions()),
                categoryCount, valueCount);
    }
}
