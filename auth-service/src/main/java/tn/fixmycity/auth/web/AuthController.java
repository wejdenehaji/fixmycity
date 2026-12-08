package tn.fixmycity.auth.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.fixmycity.auth.common.ApiException;
import tn.fixmycity.auth.common.Governorates;
import tn.fixmycity.auth.dto.Dtos.*;
import tn.fixmycity.auth.model.Role;
import tn.fixmycity.auth.model.User;
import tn.fixmycity.auth.repo.UserRepository;
import tn.fixmycity.auth.service.TokenService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
        if (users.existsByEmailIgnoreCase(r.email().trim())) throw ApiException.conflict("An account with this email already exists");
        Governorates.Gov gov = Governorates.find(r.governorate());
        if (gov == null) throw ApiException.badRequest("Unknown governorate");
        User u = new User();
        u.setEmail(r.email().trim().toLowerCase());
        u.setFullName(r.fullName().trim());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(Role.CITIZEN);
        u.setGovernorate(gov.name());
        users.save(u);
        return respond(u);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email().trim()).orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        if (!encoder.matches(r.password(), u.getPasswordHash())) throw ApiException.unauthorized("Invalid email or password");
        return respond(u);
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal Jwt jwt) {
        User u = users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(() -> ApiException.notFound("User not found"));
        return dto(u);
    }

    private AuthResponse respond(User u) { return new AuthResponse(tokens.issue(u), dto(u)); }
    private UserDto dto(User u) {
        return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getRole().name(), u.getOrganizationId(), u.getGovernorate());
    }
}
