package com.catalog.write.dto;

import com.catalog.write.domain.Property;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * @param type    TEXT (default), NUMBER or LIST. Required when creating; on update it must be omitted or unchanged.
 * @param options allowed values, only used (and required) for LIST properties
 */
public record PropertyRequest(@NotBlank @Size(max = 100) String label, Property.Type type, List<String> options) {
}
