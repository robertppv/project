package com.catalog.write.web;

import com.catalog.write.domain.Product;
import com.catalog.write.dto.ProductDto;
import com.catalog.write.dto.PropertyValueDto;
import com.catalog.write.security.Caller;
import com.catalog.write.service.ExcelImportService;
import com.catalog.write.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "CRUD and Excel import for products (scoped to the caller's organization)")
public class ProductController {

    private final ProductService productService;
    private final ExcelImportService excelImportService;

    public ProductController(ProductService productService, ExcelImportService excelImportService) {
        this.productService = productService;
        this.excelImportService = excelImportService;
    }

    @GetMapping
    @Operation(summary = "List the products of the caller's own organization")
    public List<Product> list(@AuthenticationPrincipal Jwt jwt) {
        return productService.findAll(Caller.from(jwt));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product by id")
    public Product get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return productService.findById(id, Caller.from(jwt));
    }

    @GetMapping("/{id}/property-values")
    @Operation(summary = "Stored values of the product's properties")
    public List<PropertyValueDto> propertyValues(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return productService.propertyValues(id, Caller.from(jwt)).stream()
                .map(v -> new PropertyValueDto(v.getPropertyId(), v.getValue()))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a product in the caller's organization (publishes ProductCreatedEvent)")
    public Product create(@Valid @RequestBody ProductDto dto, @AuthenticationPrincipal Jwt jwt) {
        return productService.create(dto, Caller.from(jwt));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product (publishes ProductUpdatedEvent)")
    public Product update(@PathVariable Long id, @Valid @RequestBody ProductDto dto,
                          @AuthenticationPrincipal Jwt jwt) {
        return productService.update(id, dto, Caller.from(jwt));
    }

    @PutMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Replace a product's picture with an uploaded image file (publishes ProductUpdatedEvent)")
    public Product changeImage(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                               @AuthenticationPrincipal Jwt jwt) {
        return productService.changeImage(id, file, Caller.from(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a product")
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        productService.delete(id, Caller.from(jwt));
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import products from an .xlsx file into the caller's own organization")
    public ResponseEntity<ExcelImportService.ImportResult> importExcel(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        Long target = Caller.from(jwt).orgId();
        if (target == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account does not belong to an organization");
        }
        return ResponseEntity.ok(excelImportService.importProducts(file, target));
    }
}
