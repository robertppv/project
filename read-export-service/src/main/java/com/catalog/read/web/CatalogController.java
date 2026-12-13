package com.catalog.read.web;

import com.catalog.read.domain.CatalogProduct;
import com.catalog.read.service.CatalogService;
import com.catalog.read.service.ExcelExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/catalog")
@Tag(name = "Catalog", description = "Read-only catalog listing, filtering and Excel export")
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
    @Operation(summary = "List and filter catalog products from the read model")
    public List<CatalogProduct> catalog(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        return catalogService.search(name, categoryId, minPrice, maxPrice);
    }

    @GetMapping("/export")
    @Operation(summary = "Export the catalog as an .xlsx file (Apache POI)")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        List<CatalogProduct> products = catalogService.search(name, categoryId, minPrice, maxPrice);
        byte[] bytes = excelExportService.exportToXlsx(products);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"catalog.xlsx\"")
                .contentType(MediaType.parseMediaType(XLSX_CONTENT_TYPE))
                .body(bytes);
    }
}
