package com.catalog.write.dto;

import com.catalog.write.domain.UserAccount;

import java.time.Instant;

/**
 * Account data exposed to administrators. Never includes the password hash.
 */
public record AccountDto(Long id, String username, String email, String role,
                         Long organizationId, String organizationName, String organizationType,
                         Instant createdAt) {

    public static AccountDto from(UserAccount u) {
        var org = u.getOrganization();
        return new AccountDto(u.getId(), u.getUsername(), u.getEmail(), u.getRole().name(),
                org == null ? null : org.getId(),
                org == null ? null : org.getName(),
                org == null ? null : org.getType().name(),
                u.getCreatedAt());
    }
}
