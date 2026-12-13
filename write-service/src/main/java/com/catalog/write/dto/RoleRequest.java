package com.catalog.write.dto;

import com.catalog.write.domain.UserAccount;
import jakarta.validation.constraints.NotNull;

public record RoleRequest(@NotNull UserAccount.Role role) {
}
