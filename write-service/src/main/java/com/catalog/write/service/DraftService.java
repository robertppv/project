package com.catalog.write.service;

import com.catalog.write.domain.PendingImage;
import com.catalog.write.domain.Product;
import com.catalog.write.domain.ProductDraft;
import com.catalog.write.dto.CreateDraftRequest;
import com.catalog.write.repository.PendingImageRepository;
import com.catalog.write.repository.ProductDraftRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class DraftService {

    private static final Logger log = LoggerFactory.getLogger(DraftService.class);

    private final ProductDraftRepository draftRepository;
    private final PendingImageRepository pendingImageRepository;
    private final ProductService productService;

    public DraftService(ProductDraftRepository draftRepository,
                        PendingImageRepository pendingImageRepository,
                        ProductService productService) {
        this.draftRepository = draftRepository;
        this.pendingImageRepository = pendingImageRepository;
        this.productService = productService;
    }

    public List<ProductDraft> findAll() {
        return draftRepository.findAll();
    }

    public List<ProductDraft> findPendingApproval() {
        return draftRepository.findByStatus(ProductDraft.Status.PENDING_APPROVAL);
    }

    public ProductDraft findById(Long id) {
        return draftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Draft not found: " + id));
    }

    /**
     * Creates a pending draft and marks the associated image as PROCESSED.
     * Used by the MCP server's propose_new_product tool.
     */
    @Transactional
    public ProductDraft createDraft(CreateDraftRequest req) {
        ProductDraft draft = new ProductDraft();
        draft.setProposedName(req.getProposedName());
        draft.setProposedDescription(req.getProposedDescription());
        draft.setProposedPrice(req.getProposedPrice());
        draft.setCategoryId(req.getCategoryId());
        draft.setImageId(req.getImageId());
        draft.setStatus(ProductDraft.Status.PENDING_APPROVAL);
        draft.setCreatedAt(Instant.now());
        ProductDraft saved = draftRepository.save(draft);

        if (req.getImageId() != null) {
            Optional<PendingImage> image = pendingImageRepository.findById(req.getImageId());
            image.ifPresent(img -> {
                img.setStatus(PendingImage.Status.PROCESSED);
                pendingImageRepository.save(img);
                log.info("Marked image id={} as PROCESSED (draft id={})", img.getId(), saved.getId());
            });
        }
        log.info("Created product draft id={} name={}", saved.getId(), saved.getProposedName());
        return saved;
    }

    /**
     * Moves a draft into the official Product table and publishes a created event.
     */
    @Transactional
    public Product approve(Long id) {
        ProductDraft draft = findById(id);
        if (draft.getStatus() != ProductDraft.Status.PENDING_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Draft " + id + " is not pending approval (status=" + draft.getStatus() + ")");
        }

        Product product = new Product();
        product.setName(draft.getProposedName());
        product.setDescription(draft.getProposedDescription());
        product.setPrice(draft.getProposedPrice());
        product.setStockQuantity(0);
        product.setCategoryId(draft.getCategoryId());
        product.setImageUrl(resolveImageUrl(draft.getImageId()));

        Product saved = productService.save(product, true);

        draft.setStatus(ProductDraft.Status.APPROVED);
        draftRepository.save(draft);
        log.info("Approved draft id={} -> product id={}", id, saved.getId());
        return saved;
    }

    @Transactional
    public ProductDraft reject(Long id) {
        ProductDraft draft = findById(id);
        if (draft.getStatus() != ProductDraft.Status.PENDING_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Draft " + id + " is not pending approval (status=" + draft.getStatus() + ")");
        }
        draft.setStatus(ProductDraft.Status.REJECTED);
        ProductDraft saved = draftRepository.save(draft);
        log.info("Rejected draft id={}", id);
        return saved;
    }

    private String resolveImageUrl(Long imageId) {
        if (imageId == null) {
            return null;
        }
        return pendingImageRepository.findById(imageId)
                .map(img -> "/api/internal/images/" + img.getId() + "/content")
                .orElse(null);
    }
}
