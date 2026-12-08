package tn.fixmycity.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.fixmycity.incident.common.Governorates;
import tn.fixmycity.incident.model.Category;
import tn.fixmycity.incident.model.Status;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    public record IncidentSummary(Long id, Category category, String title, String governorate, String delegation, String neighborhood,
                                  Double latitude, Double longitude, boolean approximateLocation, Status status,
                                  int reportCount, int confirmationCount, String organizationName,
                                  Instant createdAt, Instant updatedAt, Instant resolvedAt) {}
    public record TimelineItem(Long id, String kind, String fromStatus, String toStatus, String message, String actorName, String actorRole, Instant createdAt) {}
    public record Viewer(boolean authenticated, boolean reporter, boolean confirmed, boolean following, boolean canConfirm,
                         boolean canReopen, boolean canManage, boolean canAdminister) {}
    public record PrivateInfo(String street, Double latitude, Double longitude, Long assignedTechnicianId, String assignedTechnicianName) {}
    public record IncidentDetail(IncidentSummary summary, String description, String photoUrl, Long organizationId,
                                 List<TimelineItem> timeline, Viewer viewer, PrivateInfo privateInfo) {}
    public record OrgRow(IncidentSummary summary, String assignedTechnicianName, String street) {}
    public record MineRow(IncidentSummary summary, List<String> roles) {}
    public record PageDto<T>(List<T> items, int page, int size, long totalElements, int totalPages) {}
    public record SuggestionDto(Long id, Long reportId, String reportTitle, Long candidateIncidentId, String candidateTitle,
                                String candidateStatus, Double distanceKm, Instant createdAt) {}
    public record MetaDto(List<String> categories, List<String> statuses, List<Governorates.Gov> governorates) {}
    public record NamedCount(String name, long count) {}
    public record OrgStat(String name, long total, long open, long resolved, Double avgAcknowledgeHours) {}
    public record Stats(long total, long open, long resolved, long last7Days, Double avgResolutionHours, Double avgAcknowledgeHours,
                        Map<String, Long> byStatus, Map<String, Long> byCategory, List<NamedCount> byGovernorate, List<OrgStat> byOrganization) {}

    public record StatusRequest(@NotNull Status status, @Size(max = 1000) String message) {}
    public record UpdateRequest(@NotBlank @Size(max = 1000) String message) {}
    public record AckRequest(@Size(max = 1000) String message) {}
    public record AssignRequest(@NotNull Long technicianId, @NotBlank String technicianName) {}
    public record ReopenRequest(@NotBlank @Size(max = 1000) String reason) {}
    public record ConfirmRequest(Double latitude, Double longitude) {}
}
