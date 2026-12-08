package tn.fixmycity.auth.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import tn.fixmycity.auth.model.User;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class TokenService {
    private final JwtEncoder encoder;
    private final long ttlHours;

    public TokenService(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.ttl-hours:24}") long ttlHours) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(key));
        this.ttlHours = ttlHours;
    }

    public String issue(User u) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder b = JwtClaimsSet.builder()
                .subject(String.valueOf(u.getId())).issuedAt(now).expiresAt(now.plus(ttlHours, ChronoUnit.HOURS))
                .claim("email", u.getEmail()).claim("name", u.getFullName()).claim("role", u.getRole().name());
        if (u.getGovernorate() != null) b.claim("gov", u.getGovernorate());
        if (u.getOrganizationId() != null) b.claim("orgId", u.getOrganizationId());
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, b.build())).getTokenValue();
    }
}
