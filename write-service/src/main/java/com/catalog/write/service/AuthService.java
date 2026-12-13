package com.catalog.write.service;

import com.catalog.write.domain.UserAccount;
import com.catalog.write.dto.AccountDto;
import com.catalog.write.dto.AuthResponse;
import com.catalog.write.dto.LoginRequest;
import com.catalog.write.repository.UserAccountRepository;
import com.catalog.write.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AuthService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse login(LoginRequest req) {
        // Same error for unknown user and wrong password, so the response does not reveal which accounts exist.
        UserAccount user = users.findByUsernameIgnoreCase(req.username().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        var org = user.getOrganization();
        return new AuthResponse(jwtService.issue(user), user.getUsername(), user.getRole().name(),
                org == null ? null : org.getId(),
                org == null ? null : org.getName(),
                org == null ? null : org.getType().name());
    }

    public List<AccountDto> listAccounts() {
        return users.findAllByOrderByIdAsc().stream().map(AccountDto::from).toList();
    }
}
