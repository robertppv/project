package com.catalog.write.security;

import com.catalog.write.domain.Organization;
import com.catalog.write.domain.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final long expirationMinutes;

    public JwtService(JwtEncoder encoder, @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        this.encoder = encoder;
        this.expirationMinutes = expirationMinutes;
    }

    public String issue(UserAccount user) {
        Instant now = Instant.now();
        Organization org = user.getOrganization();

        List<String> roles = new ArrayList<>();
        roles.add(user.getRole().name());
        // ADMIN of the MAIN organization is the platform administrator.
        if (user.getRole() == UserAccount.Role.ADMIN && org != null && org.getType() == Organization.Type.MAIN) {
            roles.add("PLATFORM_ADMIN");
        }

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(expirationMinutes, ChronoUnit.MINUTES))
                .claim("roles", roles);
        if (org != null) {
            claims.claim("orgId", org.getId()).claim("orgType", org.getType().name());
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
