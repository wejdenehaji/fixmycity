package tn.fixmycity.organization.dto;

public final class Dtos {
    private Dtos() {}
    public record OrganizationDto(Long id, String name, String category, String description, String contactEmail, String contactPhone) {}
    public record RoutingDto(Long organizationId, String name, String category) {}
    public record TechnicianDto(Long userId, String fullName, String phone) {}
}
