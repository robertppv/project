package com.catalog.write.web;

import com.catalog.write.dto.AddMemberRequest;
import com.catalog.write.dto.MemberDto;
import com.catalog.write.dto.OrganizationDto;
import com.catalog.write.dto.OrganizationRequest;
import com.catalog.write.dto.RoleRequest;
import com.catalog.write.security.Caller;
import com.catalog.write.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/organizations")
@Tag(name = "Organizations", description = "Manage organizations (main + suppliers) and their members")
public class OrganizationController {

    private final OrganizationService service;

    public OrganizationController(OrganizationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List organizations (MAIN users: all; supplier users: their own)")
    public List<OrganizationDto> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(Caller.from(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a supplier organization (platform admin only)")
    public OrganizationDto create(@Valid @RequestBody OrganizationRequest request) {
        return service.create(request.name());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Rename an organization (platform admin, or the organization's own admin)")
    public OrganizationDto rename(@PathVariable Long id, @Valid @RequestBody OrganizationRequest request,
                                  @AuthenticationPrincipal Jwt jwt) {
        return service.rename(id, request.name(), Caller.from(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an empty supplier organization (platform admin only)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/{id}/members")
    @Operation(summary = "List the members of an organization")
    public List<MemberDto> members(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.members(id, Caller.from(jwt));
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an account inside the organization")
    public MemberDto addMember(@PathVariable Long id, @Valid @RequestBody AddMemberRequest request,
                               @AuthenticationPrincipal Jwt jwt) {
        return service.addMember(id, request, Caller.from(jwt));
    }

    @PutMapping("/{id}/members/{userId}/role")
    @Operation(summary = "Change a member's role (USER or ADMIN)")
    public MemberDto changeRole(@PathVariable Long id, @PathVariable Long userId,
                                @Valid @RequestBody RoleRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.changeRole(id, userId, request.role(), Caller.from(jwt));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a member (deletes the account)")
    public void removeMember(@PathVariable Long id, @PathVariable Long userId, @AuthenticationPrincipal Jwt jwt) {
        service.removeMember(id, userId, Caller.from(jwt));
    }
}
