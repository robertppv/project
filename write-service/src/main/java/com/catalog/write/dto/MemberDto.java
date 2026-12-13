package com.catalog.write.dto;

import com.catalog.write.domain.UserAccount;

import java.time.Instant;

public record MemberDto(Long id, String username, String email, String role, Instant createdAt) {

    public static MemberDto from(UserAccount u) {
        return new MemberDto(u.getId(), u.getUsername(), u.getEmail(), u.getRole().name(), u.getCreatedAt());
    }
}
