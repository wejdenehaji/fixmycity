package tn.fixmycity.incident.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import tn.fixmycity.incident.common.CurrentUser;
import tn.fixmycity.incident.dto.Dtos.*;
import tn.fixmycity.incident.model.Category;
import tn.fixmycity.incident.model.Status;
import tn.fixmycity.incident.service.IncidentService;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {
    private static final String ORG = "hasAnyRole('ORGANIZATION_ADMIN','TECHNICIAN','PLATFORM_ADMIN')";
    private static final String CITIZEN = "hasRole('CITIZEN')";
    private final IncidentService service;

    @GetMapping
    public PageDto<IncidentSummary> list(@RequestParam(required = false) Category category, @RequestParam(required = false) String governorate,
                                         @RequestParam(required = false) Status status, @RequestParam(required = false) String q,
                                         @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(category, governorate, status, q, page, size);
    }

    @GetMapping("/stats")
    public Stats stats() { return service.stats(null); }

    @GetMapping("/meta")
    public MetaDto meta() { return service.meta(); }

    @GetMapping("/{id}")
    public IncidentDetail detail(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { return service.detail(id, CurrentUser.from(jwt)); }

    @GetMapping("/mine")
    @PreAuthorize(CITIZEN)
    public List<MineRow> mine(@AuthenticationPrincipal Jwt jwt) { return service.mine(CurrentUser.from(jwt)); }

    @GetMapping("/suggestions/mine")
    @PreAuthorize(CITIZEN)
    public List<SuggestionDto> suggestions(@AuthenticationPrincipal Jwt jwt) { return service.mySuggestions(CurrentUser.from(jwt)); }

    @PostMapping("/suggestions/{id}/accept")
    @PreAuthorize(CITIZEN)
    public IncidentSummary accept(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { return service.acceptSuggestion(id, CurrentUser.from(jwt)); }

    @PostMapping("/suggestions/{id}/reject")
    @PreAuthorize(CITIZEN)
    public IncidentSummary reject(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { return service.rejectSuggestion(id, CurrentUser.from(jwt)); }

    @PostMapping("/{id}/confirm")
    @PreAuthorize(CITIZEN)
    public IncidentDetail confirm(@PathVariable Long id, @RequestBody(required = false) ConfirmRequest req, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser u = CurrentUser.from(jwt);
        service.confirm(id, u, req);
        return service.detail(id, u);
    }

    @PostMapping("/{id}/follow")
    @PreAuthorize(CITIZEN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void follow(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { service.follow(id, CurrentUser.from(jwt)); }

    @DeleteMapping("/{id}/follow")
    @PreAuthorize(CITIZEN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfollow(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { service.unfollow(id, CurrentUser.from(jwt)); }

    @PostMapping("/{id}/reopen")
    @PreAuthorize(CITIZEN)
    public IncidentDetail reopen(@PathVariable Long id, @Valid @RequestBody ReopenRequest req, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser u = CurrentUser.from(jwt);
        service.reopen(id, req.reason(), u);
        return service.detail(id, u);
    }

    @GetMapping("/org/mine")
    @PreAuthorize(ORG)
    public List<OrgRow> orgIncidents(@RequestParam(required = false) Status status, @AuthenticationPrincipal Jwt jwt) {
        return service.orgList(CurrentUser.from(jwt), status);
    }

    @GetMapping("/org/stats")
    @PreAuthorize(ORG)
    public Stats orgStats(@AuthenticationPrincipal Jwt jwt) { return service.orgStats(CurrentUser.from(jwt)); }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize(ORG)
    public IncidentDetail acknowledge(@PathVariable Long id, @Valid @RequestBody(required = false) AckRequest req, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser u = CurrentUser.from(jwt);
        service.acknowledge(id, req == null ? null : req.message(), u);
        return service.detail(id, u);
    }

    @PostMapping("/{id}/status")
    @PreAuthorize(ORG)
    public IncidentDetail status(@PathVariable Long id, @Valid @RequestBody StatusRequest req, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser u = CurrentUser.from(jwt);
        service.changeStatus(id, req.status(), req.message(), u);
        return service.detail(id, u);
    }

    @PostMapping("/{id}/updates")
    @PreAuthorize(ORG)
    public IncidentDetail update(@PathVariable Long id, @Valid @RequestBody UpdateRequest req, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser u = CurrentUser.from(jwt);
        service.postUpdate(id, req.message(), u);
        return service.detail(id, u);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize(ORG)
    public IncidentDetail assign(@PathVariable Long id, @Valid @RequestBody AssignRequest req, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser u = CurrentUser.from(jwt);
        service.assign(id, req.technicianId(), req.technicianName(), u);
        return service.detail(id, u);
    }
}
