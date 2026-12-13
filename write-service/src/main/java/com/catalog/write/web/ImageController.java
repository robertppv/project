package com.catalog.write.web;

import com.catalog.write.domain.PendingImage;
import com.catalog.write.security.Caller;
import com.catalog.write.service.ImageStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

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
    @Operation(summary = "Upload one or more raw images for the caller's organization; each becomes a PENDING image")
    public ResponseEntity<List<PendingImage>> upload(@RequestParam("files") MultipartFile[] files,
                                                     @AuthenticationPrincipal Jwt jwt) {
        Long orgId = Caller.from(jwt).orgId();
        if (orgId == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account does not belong to an organization");
        }
        List<PendingImage> stored = new ArrayList<>();
        for (MultipartFile file : files) {
            if (!file.isEmpty()) {
                stored.add(imageStorageService.store(file, orgId));
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(stored);
    }

    @GetMapping("/{id}/content")
    @Operation(summary = "Download the raw bytes of an image (public, used by <img> tags and the vision agent)")
    public ResponseEntity<byte[]> content(@PathVariable Long id) {
        PendingImage image = imageStorageService.get(id);
        MediaType type = MediaTypeFactory.getMediaType(image.getFileName())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().contentType(type).body(imageStorageService.readBytes(image));
    }
}
