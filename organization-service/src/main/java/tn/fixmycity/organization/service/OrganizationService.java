package tn.fixmycity.organization.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.fixmycity.organization.common.ApiException;
import tn.fixmycity.organization.common.CurrentUser;
import tn.fixmycity.organization.dto.Dtos.*;
import tn.fixmycity.organization.model.Category;
import tn.fixmycity.organization.model.Organization;
import tn.fixmycity.organization.repo.OrganizationRepository;
import tn.fixmycity.organization.repo.TechnicianRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrganizationService {
    private final OrganizationRepository organizations;
    private final TechnicianRepository technicians;

    public List<OrganizationDto> list() { return organizations.findAll().stream().map(this::dto).toList(); }

    public RoutingDto routing(String category) {
        Category c;
        try { c = Category.valueOf(category.trim().toUpperCase()); }
        catch (Exception e) { throw ApiException.badRequest("Unknown category: " + category); }
        Organization o = organizations.findByCategory(c).orElseThrow(() -> ApiException.notFound("No organization handles " + c));
        return new RoutingDto(o.getId(), o.getName(), o.getCategory().name());
    }

    public OrganizationDto me(CurrentUser u) {
        if (u.is("PLATFORM_ADMIN") || u.orgId() == null) return new OrganizationDto(0L, "All organizations (platform administrator)", null, null, null, null);
        return organizations.findById(u.orgId()).map(this::dto).orElseThrow(() -> ApiException.notFound("Organization not found"));
    }

    public List<TechnicianDto> technicians(Long orgId, CurrentUser u) {
        if (!u.is("PLATFORM_ADMIN") && !orgId.equals(u.orgId())) throw ApiException.forbidden("You can only see technicians of your own organization");
        return technicians.findByOrganizationIdOrderByFullName(orgId).stream().map(t -> new TechnicianDto(t.getUserId(), t.getFullName(), t.getPhone())).toList();
    }

    private OrganizationDto dto(Organization o) {
        return new OrganizationDto(o.getId(), o.getName(), o.getCategory().name(), o.getDescription(), o.getContactEmail(), o.getContactPhone());
    }
}
