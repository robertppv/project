package com.catalog.write.service;

import com.catalog.write.domain.PendingImage;
import com.catalog.write.repository.PendingImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class ImageStorageService {

    private static final Logger log = LoggerFactory.getLogger(ImageStorageService.class);

    private final PendingImageRepository pendingImageRepository;
    private final Path storageDir;

    public ImageStorageService(PendingImageRepository pendingImageRepository,
                               @Value("${app.image-storage-dir}") String storageDir) {
        this.pendingImageRepository = pendingImageRepository;
        this.storageDir = Paths.get(storageDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.storageDir);
            log.info("Image storage directory: {}", this.storageDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create image storage directory", e);
        }
    }

    /** Stores an upload for the AI pipeline: it becomes a PENDING image that the vision agent will pick up. */
    public PendingImage store(MultipartFile file, Long organizationId) {
        return save(file, organizationId, PendingImage.Status.PENDING);
    }

    /**
     * Stores a picture chosen for an existing product. It is saved as PROCESSED so the vision agent
     * never treats it as a new photo to analyze. Only common image formats are accepted.
     */
    public PendingImage storeProductImage(MultipartFile file, Long organizationId) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        boolean allowedExtension = name.matches(".+\\.(jpg|jpeg|png|gif|webp)$");
        if (file.isEmpty() || !allowedExtension || !type.startsWith("image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only image files (jpg, png, gif or webp) are allowed");
        }
        return save(file, organizationId, PendingImage.Status.PROCESSED);
    }

    private PendingImage save(MultipartFile file, Long organizationId, PendingImage.Status status) {
        String original = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String safeName = UUID.randomUUID() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path target = storageDir.resolve(safeName);
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to store image " + safeName, e);
        }
        PendingImage image = new PendingImage(original, target.toString(), organizationId);
        image.setStatus(status);
        PendingImage saved = pendingImageRepository.save(image);
        log.info("Stored image id={} name={} status={}", saved.getId(), original, status);
        return saved;
    }

    public PendingImage get(Long id) {
        return pendingImageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found: " + id));
    }

    public List<PendingImage> findPending() {
        return pendingImageRepository.findByStatus(PendingImage.Status.PENDING);
    }

    public byte[] readBytes(PendingImage image) {
        try {
            return Files.readAllBytes(Paths.get(image.getStoragePath()));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read image id=" + image.getId(), e);
        }
    }
}
