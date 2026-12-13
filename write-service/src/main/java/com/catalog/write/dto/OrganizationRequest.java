package com.catalog.write.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrganizationRequest(@NotBlank @Size(max = 100) String name) {
}
