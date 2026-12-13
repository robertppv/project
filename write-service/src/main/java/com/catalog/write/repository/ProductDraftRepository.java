package com.catalog.write.repository;

import com.catalog.write.domain.ProductDraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductDraftRepository extends JpaRepository<ProductDraft, Long> {
    List<ProductDraft> findByStatus(ProductDraft.Status status);
}
