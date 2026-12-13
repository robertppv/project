package com.catalog.write.service;

import com.catalog.write.domain.PendingImage;
import com.catalog.write.domain.Product;
import com.catalog.write.domain.ProductDraft;
import com.catalog.write.dto.CreateDraftRequest;
import com.catalog.write.repository.PendingImageRepository;
import com.catalog.write.repository.ProductDraftRepository;
import com.catalog.write.security.Caller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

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

    /** The drafts of the caller's own organization. */
    public List<ProductDraft> list(Caller caller, boolean pendingOnly) {
        Long scope = caller.orgId();
        if (scope == null) {
            return List.of();
        }
        return pendingOnly
                ? draftRepository.findByOrganizationIdAndStatus(scope, ProductDraft.Status.PENDING_APPROVAL)
                : draftRepository.findByOrganizationId(scope);
    }

    public ProductDraft findById(Long id, Caller caller) {
        ProductDraft draft = draftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Draft not found: " + id));
        if (!caller.canAccessOrg(draft.getOrganizationId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Draft not found: " + id);
        }
        return draft;
    }

    /**
     * Creates a pending draft and marks the associated image as PROCESSED.
     * The draft belongs to the organization that uploaded the image.
     * Used by the MCP server's propose_new_product tool.
     */
    @Transactional
    public ProductDraft createDraft(CreateDraftRequest req) {
        PendingImage image = pendingImageRepository.findById(req.getImageId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Image not found: " + req.getImageId()));

        ProductDraft draft = new ProductDraft();
        draft.setProposedName(req.getProposedName());
        draft.setProposedDescription(req.getProposedDescription());
        draft.setProposedPrice(req.getProposedPrice());
        draft.setCategoryId(req.getCategoryId());
        draft.setImageId(image.getId());
        draft.setOrganizationId(image.getOrganizationId());
        draft.setStatus(ProductDraft.Status.PENDING_APPROVAL);
        draft.setCreatedAt(Instant.now());
        ProductDraft saved = draftRepository.save(draft);

        image.setStatus(PendingImage.Status.PROCESSED);
        pendingImageRepository.save(image);
        log.info("Created product draft id={} name={} org={} (image id={} marked PROCESSED)",
                saved.getId(), saved.getProposedName(), saved.getOrganizationId(), image.getId());
        return saved;
    }

    /**
     * Moves a draft into the official Product table (of the draft's organization) and publishes a created event.
     */
    @Transactional
    public Product approve(Long id, Caller caller) {
        ProductDraft draft = findById(id, caller);
        requirePending(draft);

        Product product = new Product();
        product.setName(draft.getProposedName());
        product.setDescription(draft.getProposedDescription());
        product.setPrice(draft.getProposedPrice());
        product.setStockQuantity(0);
        product.setCategoryId(draft.getCategoryId());
        product.setImageUrl(resolveImageUrl(draft.getImageId()));
        product.setOrganizationId(draft.getOrganizationId());

        Product saved = productService.save(product, true);

        draft.setStatus(ProductDraft.Status.APPROVED);
        draftRepository.save(draft);
        log.info("Approved draft id={} -> product id={}", id, saved.getId());
        return saved;
    }

    @Transactional
    public ProductDraft reject(Long id, Caller caller) {
        ProductDraft draft = findById(id, caller);
        requirePending(draft);
        draft.setStatus(ProductDraft.Status.REJECTED);
        ProductDraft saved = draftRepository.save(draft);
        log.info("Rejected draft id={}", id);
        return saved;
    }

    private void requirePending(ProductDraft draft) {
        if (draft.getStatus() != ProductDraft.Status.PENDING_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Draft " + draft.getId() + " is not pending approval (status=" + draft.getStatus() + ")");
        }
    }

    private String resolveImageUrl(Long imageId) {
        if (imageId == null) {
            return null;
        }
        return pendingImageRepository.findById(imageId)
                .map(img -> "/api/images/" + img.getId() + "/content")
                .orElse(null);
    }
}
