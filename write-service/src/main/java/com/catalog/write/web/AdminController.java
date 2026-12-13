package com.catalog.write.web;

import com.catalog.write.dto.AccountDto;
import com.catalog.write.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Administrator-only endpoints")
public class AdminController {

    private final AuthService authService;

    public AdminController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/users")
    @Operation(summary = "List all accounts (ADMIN only)")
    public List<AccountDto> users() {
        return authService.listAccounts();
    }
}
