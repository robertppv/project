package com.catalog.write.service;

import com.catalog.write.domain.PendingImage;
import com.catalog.write.repository.PendingImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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

    public PendingImage store(MultipartFile file) {
        String original = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String safeName = UUID.randomUUID() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path target = storageDir.resolve(safeName);
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to store image " + safeName, e);
        }
        PendingImage image = new PendingImage(original, target.toString());
        PendingImage saved = pendingImageRepository.save(image);
        log.info("Stored pending image id={} name={}", saved.getId(), original);
        return saved;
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
