package tn.fixmycity.organization.web;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import tn.fixmycity.organization.common.CurrentUser;
import tn.fixmycity.organization.dto.Dtos.*;
import tn.fixmycity.organization.service.OrganizationService;

import java.util.List;

@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
public class OrganizationController {
    private static final String ORG_ADMIN = "hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')";
    private final OrganizationService service;

    @GetMapping
    public List<OrganizationDto> list() { return service.list(); }

    @GetMapping("/routing")
    public RoutingDto routing(@RequestParam String category) { return service.routing(category); }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','TECHNICIAN','PLATFORM_ADMIN')")
    public OrganizationDto me(@AuthenticationPrincipal Jwt jwt) { return service.me(CurrentUser.from(jwt)); }

    @GetMapping("/{id}/technicians")
    @PreAuthorize(ORG_ADMIN)
    public List<TechnicianDto> technicians(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { return service.technicians(id, CurrentUser.from(jwt)); }
}
