package tn.fixmycity.incident.service;

import tn.fixmycity.incident.dto.Dtos.IncidentSummary;
import tn.fixmycity.incident.dto.Dtos.TimelineItem;
import tn.fixmycity.incident.model.Incident;
import tn.fixmycity.incident.model.TimelineEntry;

public final class Mappers {
    private Mappers() {}

    public static IncidentSummary summary(Incident i) {
        return new IncidentSummary(i.getId(), i.getCategory(), i.getTitle(), i.getGovernorate(), i.getDelegation(), i.getNeighborhood(),
                i.getPublicLatitude(), i.getPublicLongitude(), i.isApproximateLocation(), i.getStatus(), i.getReportCount(),
                i.getConfirmationCount(), i.getOrganizationName(), i.getCreatedAt(), i.getUpdatedAt(), i.getResolvedAt());
    }

    public static TimelineItem item(TimelineEntry t) {
        return new TimelineItem(t.getId(), t.getKind().name(), t.getFromStatus(), t.getToStatus(), t.getMessage(), t.getActorName(), t.getActorRole(), t.getCreatedAt());
    }
}
