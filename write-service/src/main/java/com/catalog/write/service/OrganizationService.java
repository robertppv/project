package com.catalog.write.service;

import com.catalog.write.domain.Organization;
import com.catalog.write.domain.UserAccount;
import com.catalog.write.dto.AddMemberRequest;
import com.catalog.write.dto.MemberDto;
import com.catalog.write.dto.OrganizationDto;
import com.catalog.write.repository.OrganizationRepository;
import com.catalog.write.repository.ProductRepository;
import com.catalog.write.repository.UserAccountRepository;
import com.catalog.write.security.Caller;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrganizationService {

    private final OrganizationRepository orgs;
    private final UserAccountRepository users;
    private final ProductRepository products;
    private final PasswordEncoder passwordEncoder;

    public OrganizationService(OrganizationRepository orgs, UserAccountRepository users,
                               ProductRepository products, PasswordEncoder passwordEncoder) {
        this.orgs = orgs;
        this.users = users;
        this.products = products;
        this.passwordEncoder = passwordEncoder;
    }

    /** MAIN users see every organization; supplier users only their own. */
    public List<OrganizationDto> list(Caller caller) {
        List<Organization> visible;
        // The platform admin manages all organizations; everybody else only sees their own.
        if (caller.platformAdmin()) {
            visible = orgs.findAllByOrderByIdAsc();
        } else if (caller.orgId() != null) {
            visible = orgs.findById(caller.orgId()).map(List::of).orElse(List.of());
        } else {
            visible = List.of();
        }
        return visible.stream().map(this::toDto).toList();
    }

    public Organization get(Long id) {
        return orgs.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found: " + id));
    }

    @Transactional
    public OrganizationDto create(String name) {
        String clean = name.trim();
        if (orgs.existsByNameIgnoreCase(clean)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An organization with this name already exists");
        }
        return toDto(orgs.save(new Organization(clean, Organization.Type.SUPPLIER)));
    }

    @Transactional
    public OrganizationDto rename(Long id, String name, Caller caller) {
        Organization org = get(id);
        requireManage(caller, id);
        String clean = name.trim();
        if (orgs.existsByNameIgnoreCaseAndIdNot(clean, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An organization with this name already exists");
        }
        org.setName(clean);
        return toDto(orgs.save(org));
    }

    @Transactional
    public void delete(Long id) {
        Organization org = get(id);
        if (org.getType() == Organization.Type.MAIN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The main organization cannot be deleted");
        }
        if (users.countByOrganizationId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Remove all members of the organization before deleting it");
        }
        if (products.countByOrganizationId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The organization still owns products and cannot be deleted");
        }
        orgs.delete(org);
    }

    // ---------- members ----------

    public List<MemberDto> members(Long orgId, Caller caller) {
        get(orgId);
        requireManage(caller, orgId);
        return users.findByOrganizationIdOrderByIdAsc(orgId).stream().map(MemberDto::from).toList();
    }

    @Transactional
    public MemberDto addMember(Long orgId, AddMemberRequest req, Caller caller) {
        Organization org = get(orgId);
        requireManage(caller, orgId);
        requireAdminAllowed(org, req.role());
        String username = req.username().trim();
        String email = req.email().trim();
        if (users.existsByUsernameIgnoreCase(username) || users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email already in use");
        }
        UserAccount saved = users.save(new UserAccount(
                username, email, passwordEncoder.encode(req.password()), req.role(), org));
        return MemberDto.from(saved);
    }

    @Transactional
    public MemberDto changeRole(Long orgId, Long userId, UserAccount.Role role, Caller caller) {
        Organization org = get(orgId);
        requireManage(caller, orgId);
        requireAdminAllowed(org, role);
        UserAccount member = memberOf(orgId, userId);
        if (member.getRole() == UserAccount.Role.ADMIN && role != UserAccount.Role.ADMIN) {
            requireAnotherAdmin(orgId);
        }
        member.setRole(role);
        return MemberDto.from(users.save(member));
    }

    @Transactional
    public void removeMember(Long orgId, Long userId, Caller caller) {
        get(orgId);
        requireManage(caller, orgId);
        UserAccount member = memberOf(orgId, userId);
        if (member.getUsername().equalsIgnoreCase(caller.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot remove your own account");
        }
        if (member.getRole() == UserAccount.Role.ADMIN) {
            requireAnotherAdmin(orgId);
        }
        users.delete(member);
    }

    // ---------- helpers ----------

    /** Only the platform admin (ADMIN of the main organization) manages organizations and their members. */
    private void requireManage(Caller caller, Long orgId) {
        if (!caller.platformAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the platform administrator can do this");
        }
    }

    /** ADMIN accounts exist only in the main organization. */
    private void requireAdminAllowed(Organization org, UserAccount.Role role) {
        if (role == UserAccount.Role.ADMIN && org.getType() != Organization.Type.MAIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Administrators can only be created in the main organization");
        }
    }

    private UserAccount memberOf(Long orgId, Long userId) {
        UserAccount user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found: " + userId));
        if (user.getOrganization() == null || !orgId.equals(user.getOrganization().getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found: " + userId);
        }
        return user;
    }

    /** An organization must always keep at least one ADMIN, otherwise nobody could manage it. */
    private void requireAnotherAdmin(Long orgId) {
        if (users.countByOrganizationIdAndRole(orgId, UserAccount.Role.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An organization must keep at least one administrator");
        }
    }

    private OrganizationDto toDto(Organization o) {
        return new OrganizationDto(o.getId(), o.getName(), o.getType().name(), o.getCreatedAt(),
                users.countByOrganizationId(o.getId()), products.countByOrganizationId(o.getId()));
    }
}
