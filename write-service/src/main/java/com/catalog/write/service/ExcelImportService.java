package com.catalog.write.service;

import com.catalog.write.domain.Product;
import com.catalog.write.repository.ProductRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Parses an .xlsx file with Apache POI and upserts products.
 *
 * Expected header row (first row), case-insensitive, flexible order:
 *   name | description | price | stockQuantity | categoryId | imageUrl
 */
@Service
public class ExcelImportService {

    private static final Logger log = LoggerFactory.getLogger(ExcelImportService.class);

    private final ProductRepository productRepository;
    private final ProductService productService;
    private final DataFormatter formatter = new DataFormatter();

    public ExcelImportService(ProductRepository productRepository, ProductService productService) {
        this.productRepository = productRepository;
        this.productService = productService;
    }

    public record ImportResult(int created, int updated, List<String> errors) {
    }

    @Transactional
    public ImportResult importProducts(MultipartFile file, Long organizationId) {
        int created = 0;
        int updated = 0;
        List<String> errors = new ArrayList<>();

        try (InputStream in = file.getInputStream(); Workbook workbook = new XSSFWorkbook(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null) {
                throw new IllegalArgumentException("The spreadsheet is empty (no header row).");
            }
            ColumnIndex cols = resolveColumns(header);

            int lastRow = sheet.getLastRowNum();
            for (int r = header.getRowNum() + 1; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null || isEmptyRow(row)) {
                    continue;
                }
                try {
                    String name = getString(row, cols.name);
                    if (name == null || name.isBlank()) {
                        continue; // skip rows without a name
                    }

                    Optional<Product> existing = productRepository.findByOrganizationIdAndNameIgnoreCase(organizationId, name.trim());
                    Product product = existing.orElseGet(Product::new);
                    boolean isNew = existing.isEmpty();

                    product.setOrganizationId(organizationId);
                    product.setName(name.trim());
                    product.setDescription(getString(row, cols.description));
                    product.setPrice(getBigDecimal(row, cols.price));
                    product.setStockQuantity(getInt(row, cols.stockQuantity));
                    product.setCategoryId(getLong(row, cols.categoryId));
                    product.setImageUrl(getString(row, cols.imageUrl));

                    productService.save(product, isNew);
                    if (isNew) {
                        created++;
                    } else {
                        updated++;
                    }
                } catch (Exception rowEx) {
                    errors.add("Row " + (r + 1) + ": " + rowEx.getMessage());
                    log.warn("Import error on row {}: {}", r + 1, rowEx.getMessage());
                }
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the .xlsx file: " + e.getMessage(), e);
        }

        log.info("Excel import finished: created={} updated={} errors={}", created, updated, errors.size());
        return new ImportResult(created, updated, errors);
    }

    private record ColumnIndex(int name, int description, int price, int stockQuantity, int categoryId, int imageUrl) {
    }

    private ColumnIndex resolveColumns(Row header) {
        int name = -1, description = -1, price = -1, stock = -1, category = -1, image = -1;
        for (Cell cell : header) {
            String h = formatter.formatCellValue(cell).trim().toLowerCase();
            switch (h) {
                case "name", "nume" -> name = cell.getColumnIndex();
                case "description", "descriere" -> description = cell.getColumnIndex();
                case "price", "pret", "preț" -> price = cell.getColumnIndex();
                case "stockquantity", "stock", "stoc", "cantitate" -> stock = cell.getColumnIndex();
                case "categoryid", "category_id", "categorie", "category" -> category = cell.getColumnIndex();
                case "imageurl", "image_url", "image", "imagine" -> image = cell.getColumnIndex();
                default -> { /* ignore unknown columns */ }
            }
        }
        if (name == -1) {
            throw new IllegalArgumentException("Missing required 'name' column in the header row.");
        }
        return new ColumnIndex(name, description, price, stock, category, image);
    }

    private boolean isEmptyRow(Row row) {
        for (Cell cell : row) {
            if (!formatter.formatCellValue(cell).trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private String getString(Row row, int col) {
        if (col < 0) {
            return null;
        }
        Cell cell = row.getCell(col);
        if (cell == null) {
            return null;
        }
        String value = formatter.formatCellValue(cell).trim();
        return value.isEmpty() ? null : value;
    }

    private BigDecimal getBigDecimal(Row row, int col) {
        String raw = getString(row, col);
        if (raw == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(raw.replace(",", "."));
    }

    private Integer getInt(Row row, int col) {
        String raw = getString(row, col);
        if (raw == null) {
            return 0;
        }
        return (int) Math.round(Double.parseDouble(raw.replace(",", ".")));
    }

    private Long getLong(Row row, int col) {
        String raw = getString(row, col);
        if (raw == null) {
            return null;
        }
        return (long) Math.round(Double.parseDouble(raw.replace(",", ".")));
    }
}
