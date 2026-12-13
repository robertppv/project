package com.catalog.write.web;

import com.catalog.write.domain.Category;
import com.catalog.write.domain.PendingImage;
import com.catalog.write.domain.ProductDraft;
import com.catalog.write.dto.CreateDraftRequest;
import com.catalog.write.repository.PendingImageRepository;
import com.catalog.write.service.CategoryService;
import com.catalog.write.service.DraftService;
import com.catalog.write.service.ImageStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Internal endpoints consumed by the MCP server. Not intended for public clients.
 */
@RestController
@RequestMapping("/api/internal")
@Tag(name = "Internal (MCP)", description = "Endpoints used by the MCP server")
public class InternalController {

    private final ImageStorageService imageStorageService;
    private final CategoryService categoryService;
    private final DraftService draftService;
    private final PendingImageRepository pendingImageRepository;

    public InternalController(ImageStorageService imageStorageService,
                              CategoryService categoryService,
                              DraftService draftService,
                              PendingImageRepository pendingImageRepository) {
        this.imageStorageService = imageStorageService;
        this.categoryService = categoryService;
        this.draftService = draftService;
        this.pendingImageRepository = pendingImageRepository;
    }

    @GetMapping("/images/pending")
    @Operation(summary = "List images with status PENDING")
    public List<PendingImage> pendingImages() {
        return imageStorageService.findPending();
    }

    @GetMapping(value = "/images/{id}/content")
    @Operation(summary = "Download the raw bytes of an image")
    public ResponseEntity<byte[]> imageContent(@PathVariable Long id) {
        PendingImage image = pendingImageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found: " + id));
        byte[] bytes = imageStorageService.readBytes(image);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }

    @GetMapping("/categories")
    @Operation(summary = "List existing categories")
    public List<Category> categories() {
        return categoryService.findAll();
    }

    @PostMapping("/drafts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a PENDING_APPROVAL draft and mark the image PROCESSED")
    public ProductDraft createDraft(@Valid @RequestBody CreateDraftRequest req) {
        return draftService.createDraft(req);
    }
}
