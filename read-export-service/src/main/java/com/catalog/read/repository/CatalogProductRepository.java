package com.catalog.read.repository;

import com.catalog.read.domain.CatalogProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface CatalogProductRepository extends JpaRepository<CatalogProduct, Long> {

    /**
     * Filters the read model. The name filter is applied via a pre-built lowercase pattern plus a
     * boolean flag, so no bare null is ever passed into a string function (which PostgreSQL would
     * otherwise reject with "function lower(bytea) does not exist").
     */
    @Query("""
            SELECT p FROM CatalogProduct p
            WHERE (:nameProvided = false OR LOWER(p.name) LIKE :namePattern)
              AND (:categoryId IS NULL OR p.categoryId = :categoryId)
              AND (:organizationId IS NULL OR p.organizationId = :organizationId)
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
            ORDER BY p.id
            """)
    List<CatalogProduct> search(@Param("nameProvided") boolean nameProvided,
                                @Param("namePattern") String namePattern,
                                @Param("categoryId") Long categoryId,
                                @Param("organizationId") Long organizationId,
                                @Param("minPrice") BigDecimal minPrice,
                                @Param("maxPrice") BigDecimal maxPrice);
}
