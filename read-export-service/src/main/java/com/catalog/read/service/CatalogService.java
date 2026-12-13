package com.catalog.read.service;

import com.catalog.read.domain.CatalogProduct;
import com.catalog.read.repository.CatalogProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CatalogService {

    private final CatalogProductRepository repository;

    public CatalogService(CatalogProductRepository repository) {
        this.repository = repository;
    }

    public List<CatalogProduct> search(String name, Long categoryId, Long organizationId,
                                       BigDecimal minPrice, BigDecimal maxPrice) {
        boolean nameProvided = name != null && !name.isBlank();
        String namePattern = nameProvided ? "%" + name.trim().toLowerCase() + "%" : "%";
        return repository.search(nameProvided, namePattern, categoryId, organizationId, minPrice, maxPrice);
    }
}
