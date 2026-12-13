package com.catalog.write.repository;

import com.catalog.write.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByOrganizationIdAndNameIgnoreCase(Long organizationId, String name);

    List<Product> findByOrganizationIdOrderByIdAsc(Long organizationId);

    long countByOrganizationId(Long organizationId);

    long countByCategoryId(Long categoryId);

    List<Product> findByOrganizationIdIsNull();
}
