package tn.fixmycity.notification.common;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

@Component
public class TokenAuth {
    private final JwtDecoder decoder;
    public TokenAuth(JwtDecoder decoder) { this.decoder = decoder; }

    public CurrentUser authenticate(String authorizationHeader, String tokenParam) {
        String token = null;
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) token = authorizationHeader.substring(7);
        else if (tokenParam != null && !tokenParam.isBlank()) token = tokenParam;
        if (token == null) throw ApiException.unauthorized("Missing token");
        try {
            return CurrentUser.from(decoder.decode(token));
        } catch (JwtException e) {
            throw ApiException.unauthorized("Invalid or expired token");
        }
    }
}
