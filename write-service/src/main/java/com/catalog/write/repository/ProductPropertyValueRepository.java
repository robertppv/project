package com.catalog.write.repository;

import com.catalog.write.domain.ProductPropertyValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductPropertyValueRepository extends JpaRepository<ProductPropertyValue, Long> {

    List<ProductPropertyValue> findByProductId(Long productId);

    Optional<ProductPropertyValue> findByProductIdAndPropertyId(Long productId, Long propertyId);

    boolean existsByPropertyIdAndValue(Long propertyId, String value);

    void deleteByProductId(Long productId);

    void deleteByPropertyId(Long propertyId);

    /** Rows of [propertyId, number of products that have a value for it]. */
    @Query("select v.propertyId, count(v) from ProductPropertyValue v group by v.propertyId")
    List<Object[]> countByProperty();
}
