package com.catalog.write.web;

import com.catalog.write.dto.PropertyDto;
import com.catalog.write.dto.PropertyRequest;
import com.catalog.write.service.PropertyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/properties")
@Tag(name = "Properties", description = "Product properties that can be assigned to categories (platform admin writes)")
public class PropertyController {

    private final PropertyService service;

    public PropertyController(PropertyService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List all properties ordered by label, with category and product usage counts")
    public List<PropertyDto> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a property (type TEXT, NUMBER or LIST; LIST needs options)")
    public PropertyDto create(@Valid @RequestBody PropertyRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Change a property's label and, for LIST properties, its options (the type is fixed)")
    public PropertyDto update(@PathVariable Long id, @Valid @RequestBody PropertyRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a property: removed from all categories and its product values are deleted")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
