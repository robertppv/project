package com.catalog.write.service;

import com.catalog.write.domain.Category;
import com.catalog.write.domain.Property;
import com.catalog.write.dto.PropertyDto;
import com.catalog.write.dto.PropertyRequest;
import com.catalog.write.repository.CategoryRepository;
import com.catalog.write.repository.ProductPropertyValueRepository;
import com.catalog.write.repository.PropertyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Service
public class PropertyService {

    private static final int MAX_OPTION_LENGTH = 200;

    private final PropertyRepository properties;
    private final CategoryRepository categories;
    private final ProductPropertyValueRepository values;

    public PropertyService(PropertyRepository properties, CategoryRepository categories,
                           ProductPropertyValueRepository values) {
        this.properties = properties;
        this.categories = categories;
        this.values = values;
    }

    /** All properties ordered by label, with how many categories and products use each one. */
    @Transactional(readOnly = true)
    public List<PropertyDto> list() {
        Map<Long, Long> categoryCounts = new HashMap<>();
        for (Category c : categories.findAll()) {
            for (Long propertyId : c.getPropertyIds()) {
                categoryCounts.merge(propertyId, 1L, Long::sum);
            }
        }
        Map<Long, Long> valueCounts = new HashMap<>();
        for (Object[] row : values.countByProperty()) {
            valueCounts.put((Long) row[0], (Long) row[1]);
        }
        return properties.findAllByOrderByLabelAsc().stream()
                .map(p -> PropertyDto.from(p, categoryCounts.getOrDefault(p.getId(), 0L),
                        valueCounts.getOrDefault(p.getId(), 0L)))
                .toList();
    }

    @Transactional
    public PropertyDto create(PropertyRequest req) {
        String label = req.label().trim();
        if (properties.existsByLabelIgnoreCase(label)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A property with this label already exists");
        }
        Property.Type type = req.type() == null ? Property.Type.TEXT : req.type();
        Property saved = properties.save(new Property(label, type, cleanOptions(type, req.options())));
        return PropertyDto.from(saved, 0, 0);
    }

    @Transactional
    public PropertyDto update(Long id, PropertyRequest req) {
        Property property = find(id);
        if (req.type() != null && req.type() != property.getType()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The type of a property cannot be changed after it is created");
        }
        String label = req.label().trim();
        if (properties.existsByLabelIgnoreCaseAndIdNot(label, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A property with this label already exists");
        }
        property.setLabel(label);

        if (property.getType() == Property.Type.LIST) {
            List<String> newOptions = cleanOptions(Property.Type.LIST, req.options());
            // An option that products still use cannot be removed.
            for (String old : property.getOptions()) {
                if (!newOptions.contains(old) && values.existsByPropertyIdAndValue(id, old)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "The option \"" + old + "\" is used by products and cannot be removed");
                }
            }
            property.setOptions(newOptions);
        }
        Property saved = properties.save(property);
        return PropertyDto.from(saved, countCategories(id), countValues(id));
    }

    /** Removes the property from every category, deletes the values products have for it, then the property. */
    @Transactional
    public void delete(Long id) {
        Property property = find(id);
        for (Category c : categories.findAll()) {
            if (c.getPropertyIds().remove(id)) {
                categories.save(c);
            }
        }
        values.deleteByPropertyId(id);
        properties.delete(property);
    }

    private Property find(Long id) {
        return properties.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found: " + id));
    }

    private long countCategories(Long id) {
        return categories.findAll().stream().filter(c -> c.getPropertyIds().contains(id)).count();
    }

    private long countValues(Long id) {
        return values.countByProperty().stream()
                .filter(row -> id.equals(row[0])).map(row -> (Long) row[1]).findFirst().orElse(0L);
    }

    /** Only LIST properties keep options. They are trimmed, de-duplicated and must not be empty. */
    private List<String> cleanOptions(Property.Type type, List<String> raw) {
        if (type != Property.Type.LIST) {
            return List.of();
        }
        LinkedHashSet<String> clean = new LinkedHashSet<>();
        if (raw != null) {
            for (String option : raw) {
                String trimmed = option == null ? "" : option.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (trimmed.length() > MAX_OPTION_LENGTH) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "An option can have at most " + MAX_OPTION_LENGTH + " characters");
                }
                clean.add(trimmed);
            }
        }
        if (clean.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A list property needs at least one option");
        }
        return new ArrayList<>(clean);
    }
}
