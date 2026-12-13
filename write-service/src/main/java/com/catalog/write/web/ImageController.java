package com.catalog.write.web;

import com.catalog.write.domain.PendingImage;
import com.catalog.write.service.ImageStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/images")
@Tag(name = "Images", description = "Upload raw product images for the AI vision pipeline")
public class ImageController {

    private final ImageStorageService imageStorageService;

    public ImageController(ImageStorageService imageStorageService) {
        this.imageStorageService = imageStorageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload one or more raw images; each becomes a PENDING image record")
    public ResponseEntity<List<PendingImage>> upload(@RequestParam("files") MultipartFile[] files) {
        List<PendingImage> stored = new ArrayList<>();
        for (MultipartFile file : files) {
            if (!file.isEmpty()) {
                stored.add(imageStorageService.store(file));
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(stored);
    }
}
