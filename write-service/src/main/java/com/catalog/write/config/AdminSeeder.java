package com.catalog.write.config;

import com.catalog.write.domain.Organization;
import com.catalog.write.domain.PendingImage;
import com.catalog.write.domain.Product;
import com.catalog.write.domain.ProductDraft;
import com.catalog.write.domain.UserAccount;
import com.catalog.write.event.EventPublisher;
import com.catalog.write.repository.OrganizationRepository;
import com.catalog.write.repository.PendingImageRepository;
import com.catalog.write.repository.ProductDraftRepository;
import com.catalog.write.repository.ProductRepository;
import com.catalog.write.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * On startup: makes sure the MAIN organization and the initial administrator exist, and moves any data that
 * predates organizations (accounts, products, images, drafts) into the MAIN organization.
 * Credentials come from ADMIN_USERNAME / ADMIN_EMAIL / ADMIN_PASSWORD.
 */
@Component
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final OrganizationRepository orgs;
    private final UserAccountRepository users;
    private final ProductRepository products;
    private final PendingImageRepository images;
    private final ProductDraftRepository drafts;
    private final EventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;
    private final String mainOrgName;
    private final String username;
    private final String email;
    private final String password;

    public AdminSeeder(OrganizationRepository orgs, UserAccountRepository users, ProductRepository products,
                       PendingImageRepository images, ProductDraftRepository drafts, EventPublisher eventPublisher,
                       PasswordEncoder passwordEncoder,
                       @Value("${app.main-org-name}") String mainOrgName,
                       @Value("${app.admin.username}") String username,
                       @Value("${app.admin.email}") String email,
                       @Value("${app.admin.password}") String password) {
        this.orgs = orgs;
        this.users = users;
        this.products = products;
        this.images = images;
        this.drafts = drafts;
        this.eventPublisher = eventPublisher;
        this.passwordEncoder = passwordEncoder;
        this.mainOrgName = mainOrgName;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Organization main = orgs.findFirstByType(Organization.Type.MAIN)
                .orElseGet(() -> {
                    log.info("Created the main organization '{}'", mainOrgName);
                    return orgs.save(new Organization(mainOrgName, Organization.Type.MAIN));
                });

        if (!users.existsByUsernameIgnoreCase(username)) {
            users.save(new UserAccount(username, email, passwordEncoder.encode(password),
                    UserAccount.Role.ADMIN, main));
            log.info("Created initial admin account '{}'", username);
        }

        // Administrators exist only in the main organization: accounts that were ADMIN of a supplier become members.
        List<UserAccount> supplierAdmins = users.findAllByOrderByIdAsc().stream()
                .filter(u -> u.getRole() == UserAccount.Role.ADMIN
                        && u.getOrganization() != null
                        && u.getOrganization().getType() != Organization.Type.MAIN)
                .toList();
        supplierAdmins.forEach(u -> u.setRole(UserAccount.Role.USER));
        users.saveAll(supplierAdmins);
        if (!supplierAdmins.isEmpty()) {
            log.info("Changed {} supplier administrator account(s) to regular members", supplierAdmins.size());
        }

        // Data created before organizations existed belongs to the main organization.
        List<UserAccount> orphanUsers = users.findByOrganizationIsNull();
        orphanUsers.forEach(u -> u.setOrganization(main));
        users.saveAll(orphanUsers);

        List<PendingImage> orphanImages = images.findByOrganizationIdIsNull();
        orphanImages.forEach(i -> i.setOrganizationId(main.getId()));
        images.saveAll(orphanImages);

        List<ProductDraft> orphanDrafts = drafts.findByOrganizationIdIsNull();
        orphanDrafts.forEach(d -> d.setOrganizationId(main.getId()));
        drafts.saveAll(orphanDrafts);

        List<Product> orphanProducts = products.findByOrganizationIdIsNull();
        orphanProducts.forEach(p -> p.setOrganizationId(main.getId()));
        products.saveAll(orphanProducts);
        // Re-publish so the read model also learns each product's organization.
        for (Product p : orphanProducts) {
            try {
                eventPublisher.publishUpdated(p);
            } catch (RuntimeException e) {
                log.warn("Could not republish product {} after assigning its organization: {}", p.getId(), e.getMessage());
            }
        }

        int moved = orphanUsers.size() + orphanImages.size() + orphanDrafts.size() + orphanProducts.size();
        if (moved > 0) {
            log.info("Assigned {} pre-existing record(s) to the main organization", moved);
        }
    }
}
