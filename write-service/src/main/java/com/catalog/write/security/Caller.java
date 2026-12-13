package com.catalog.write.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

/**
 * The authenticated user as described by the JWT claims (roles, orgId, orgType).
 *
 * <p>Every user only ever sees and changes the data of their own organization. ADMIN exists only in the
 * MAIN organization and is the platform administrator (settings, organizations, accounts); it grants no access
 * to the products of other organizations.
 *
 * @param orgId the caller's organization (null if the token carries none)
 * @param main  true when the caller belongs to the MAIN organization
 * @param admin true when the caller has the ADMIN role
 */
public record Caller(String username, Long orgId, boolean main, boolean admin) {

    public static Caller from(Jwt jwt) {
        Object org = jwt.getClaim("orgId");
        Long orgId = org instanceof Number n ? n.longValue() : null;
        List<String> roles = jwt.getClaimAsStringList("roles");
        boolean admin = roles != null && roles.contains("ADMIN");
        boolean main = "MAIN".equals(jwt.getClaimAsString("orgType"));
        return new Caller(jwt.getSubject(), orgId, main, admin);
    }

    /** ADMIN of the MAIN organization: manages organizations, accounts, categories and properties. */
    public boolean platformAdmin() {
        return main && admin;
    }

    /** True only for the caller's own organization. */
    public boolean canAccessOrg(Long organizationId) {
        return organizationId != null && organizationId.equals(orgId);
    }
}
