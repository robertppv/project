package com.catalog.write.web;

import com.catalog.write.domain.Product;
import com.catalog.write.domain.ProductDraft;
import com.catalog.write.security.Caller;
import com.catalog.write.service.DraftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/drafts")
@Tag(name = "Drafts", description = "Review AI-generated product drafts (scoped to the caller's organization)")
public class DraftController {

    private final DraftService draftService;

    public DraftController(DraftService draftService) {
        this.draftService = draftService;
    }

    @GetMapping
    @Operation(summary = "List the drafts of the caller's own organization (optionally only those pending approval)")
    public List<ProductDraft> list(@RequestParam(name = "pendingOnly", defaultValue = "false") boolean pendingOnly,
                                   @AuthenticationPrincipal Jwt jwt) {
        return draftService.list(Caller.from(jwt), pendingOnly);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a draft by id")
    public ProductDraft get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return draftService.findById(id, Caller.from(jwt));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a draft: move it into the Product table and publish an event")
    public Product approve(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return draftService.approve(id, Caller.from(jwt));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a draft")
    public ProductDraft reject(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return draftService.reject(id, Caller.from(jwt));
    }
}
