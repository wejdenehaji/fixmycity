package tn.fixmycity.organization.common;

import org.springframework.security.oauth2.jwt.Jwt;

public record CurrentUser(Long id, String name, String email, String role, Long orgId, String governorate) {
    public static CurrentUser from(Jwt jwt) {
        if (jwt == null) return null;
        Object org = jwt.getClaim("orgId");
        return new CurrentUser(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("name"), jwt.getClaimAsString("email"),
                jwt.getClaimAsString("role"), org instanceof Number n ? n.longValue() : null, jwt.getClaimAsString("gov"));
    }
    public boolean is(String r) { return r != null && r.equals(role); }
    public boolean isOrgStaff() { return is("ORGANIZATION_ADMIN") || is("TECHNICIAN"); }
}
