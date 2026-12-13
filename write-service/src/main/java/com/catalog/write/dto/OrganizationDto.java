package com.catalog.write.dto;

import java.time.Instant;

public record OrganizationDto(Long id, String name, String type, Instant createdAt,
                              long memberCount, long productCount) {
}
