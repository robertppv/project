package com.catalog.write.service;

import com.catalog.write.domain.Category;
import com.catalog.write.domain.Product;
import com.catalog.write.domain.ProductPropertyValue;
import com.catalog.write.domain.Property;
import com.catalog.write.repository.CategoryRepository;
import com.catalog.write.repository.ProductPropertyValueRepository;
import com.catalog.write.repository.PropertyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Stores and validates the values products have for the properties of their category. */
@Service
public class PropertyValueService {

    private static final int MAX_TEXT_LENGTH = 500;

    private final ProductPropertyValueRepository values;
    private final PropertyRepository properties;
    private final CategoryRepository categories;

    public PropertyValueService(ProductPropertyValueRepository values, PropertyRepository properties,
                                CategoryRepository categories) {
        this.values = values;
        this.properties = properties;
        this.categories = categories;
    }

    public List<ProductPropertyValue> valuesOf(Long productId) {
        return values.findByProductId(productId);
    }

    @Transactional
    public void deleteForProduct(Long productId) {
        values.deleteByProductId(productId);
    }

    /**
     * Applies the submitted values. Only properties of the product's category are accepted, a blank value
     * clears the stored one, and properties that are not in the map are left untouched.
     */
    @Transactional
    public void replace(Product product, Map<Long, String> submitted) {
        if (submitted == null || submitted.isEmpty()) {
            return;
        }
        Set<Long> allowed = product.getCategoryId() == null ? Set.of()
                : categories.findById(product.getCategoryId()).map(Category::getPropertyIds).orElse(Set.of());
        Map<Long, Property> known = properties.findAllById(submitted.keySet()).stream()
                .collect(Collectors.toMap(Property::getId, Function.identity()));

        for (Map.Entry<Long, String> entry : submitted.entrySet()) {
            Property property = known.get(entry.getKey());
            if (property == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown property id " + entry.getKey());
            }
            if (!allowed.contains(property.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "The property \"" + property.getLabel() + "\" does not belong to the product's category");
            }
            String raw = entry.getValue() == null ? "" : entry.getValue().trim();
            var existing = values.findByProductIdAndPropertyId(product.getId(), property.getId());
            if (raw.isEmpty()) {
                existing.ifPresent(values::delete);
                continue;
            }
            String normalized = validate(property, raw);
            if (existing.isPresent()) {
                existing.get().setValue(normalized);
                values.save(existing.get());
            } else {
                values.save(new ProductPropertyValue(product.getId(), property.getId(), normalized));
            }
        }
    }

    private String validate(Property property, String value) {
        switch (property.getType()) {
            case NUMBER -> {
                try {
                    return new BigDecimal(value.replace(',', '.')).stripTrailingZeros().toPlainString();
                } catch (NumberFormatException e) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "\"" + property.getLabel() + "\" must be a number");
                }
            }
            case LIST -> {
                if (!property.getOptions().contains(value)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "\"" + value + "\" is not an option of \"" + property.getLabel() + "\"");
                }
                return value;
            }
            default -> {
                if (value.length() > MAX_TEXT_LENGTH) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "\"" + property.getLabel() + "\" can have at most " + MAX_TEXT_LENGTH + " characters");
                }
                return value;
            }
        }
    }
}
