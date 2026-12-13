package com.catalog.write.repository;

import com.catalog.write.domain.PendingImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PendingImageRepository extends JpaRepository<PendingImage, Long> {
    List<PendingImage> findByStatus(PendingImage.Status status);

    List<PendingImage> findByOrganizationIdIsNull();
}
