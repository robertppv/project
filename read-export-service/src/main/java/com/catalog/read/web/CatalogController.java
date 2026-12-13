package com.catalog.read.web;

import com.catalog.read.domain.CatalogProduct;
import com.catalog.read.service.CatalogService;
import com.catalog.read.service.ExcelExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/catalog")
@Tag(name = "Catalog", description = "Read-only catalog listing, filtering and Excel export "
        + "(always limited to the caller's own organization)")
public class CatalogController {

    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final CatalogService catalogService;
    private final ExcelExportService excelExportService;

    public CatalogController(CatalogService catalogService, ExcelExportService excelExportService) {
        this.catalogService = catalogService;
        this.excelExportService = excelExportService;
    }

    @GetMapping
    @Operation(summary = "List and filter the products of the caller's own organization")
    public List<CatalogProduct> catalog(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @AuthenticationPrincipal Jwt jwt) {
        return catalogService.search(name, categoryId, ownOrganization(jwt), minPrice, maxPrice);
    }

    @GetMapping("/export")
    @Operation(summary = "Export the caller's own organization's catalog as an .xlsx file (Apache POI). "
            + "Pass ids=1,2,3 to export only those products.")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) List<Long> ids,
            @AuthenticationPrincipal Jwt jwt) {
        List<CatalogProduct> products =
                catalogService.search(name, categoryId, ownOrganization(jwt), minPrice, maxPrice);
        if (ids != null && !ids.isEmpty()) {
            // Export only the selected products. The organization scope above still applies.
            Set<Long> wanted = new HashSet<>(ids);
            products = products.stream().filter(p -> wanted.contains(p.getId())).toList();
        }
        byte[] bytes = excelExportService.exportToXlsx(products);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"catalog.xlsx\"")
                .contentType(MediaType.parseMediaType(XLSX_CONTENT_TYPE))
                .body(bytes);
    }

    /** Every user, including those of the main organization, only gets the organization in their token. */
    private Long ownOrganization(Jwt jwt) {
        Object org = jwt.getClaim("orgId");
        if (org instanceof Number n) {
            return n.longValue();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account does not belong to an organization");
    }
}
