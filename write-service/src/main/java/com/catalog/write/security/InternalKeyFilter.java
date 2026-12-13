package com.catalog.write.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Grants ROLE_INTERNAL to calls under /api/internal/** that carry the shared X-Internal-Key header.
 * Created manually in SecurityConfig (not a @Component) so it is only registered in the security chain.
 */
public class InternalKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Internal-Key";

    private final byte[] expectedKey;

    public InternalKeyFilter(String key) {
        this.expectedKey = key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getRequestURI().startsWith("/api/internal/")) {
            String provided = request.getHeader(HEADER);
            if (provided != null
                    && MessageDigest.isEqual(provided.getBytes(StandardCharsets.UTF_8), expectedKey)) {
                SecurityContextHolder.getContext().setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(
                                "internal-service", null, List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"))));
            }
        }
        chain.doFilter(request, response);
    }
}
