package com.catalog.write.dto;

public record AuthResponse(String token, String username, String role,
                           Long organizationId, String organizationName, String organizationType) {
}
