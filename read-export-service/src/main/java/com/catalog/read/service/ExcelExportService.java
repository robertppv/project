package com.catalog.read.service;

import com.catalog.read.domain.CatalogProduct;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

@Service
public class ExcelExportService {

    private static final String[] HEADERS =
            {"id", "name", "description", "price", "stockQuantity", "categoryId", "imageUrl"};

    public byte[] exportToXlsx(List<CatalogProduct> products) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Catalog");

            CellStyle headerStyle = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);

            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (CatalogProduct p : products) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(p.getId() == null ? 0 : p.getId());
                row.createCell(1).setCellValue(nullSafe(p.getName()));
                row.createCell(2).setCellValue(nullSafe(p.getDescription()));
                row.createCell(3).setCellValue(p.getPrice() == null ? 0 : p.getPrice().doubleValue());
                row.createCell(4).setCellValue(p.getStockQuantity() == null ? 0 : p.getStockQuantity());
                row.createCell(5).setCellValue(p.getCategoryId() == null ? 0 : p.getCategoryId());
                row.createCell(6).setCellValue(nullSafe(p.getImageUrl()));
            }

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to generate Excel export", e);
        }
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
