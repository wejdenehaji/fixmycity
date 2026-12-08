package tn.fixmycity.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import tn.fixmycity.notification.common.ApiException;
import tn.fixmycity.notification.common.CurrentUser;
import tn.fixmycity.notification.dto.NotificationDto;
import tn.fixmycity.notification.model.Notification;
import tn.fixmycity.notification.repo.NotificationRepository;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private final NotificationRepository repo;
    private final Sinks.Many<NotificationDto> sink = Sinks.many().multicast().directBestEffort();

    public Flux<NotificationDto> stream() { return sink.asFlux(); }

    public static boolean visibleTo(NotificationDto n, CurrentUser u) {
        if (n.userId() != null && n.userId().equals(u.id())) return true;
        return n.organizationId() != null && n.organizationId().equals(u.orgId());
    }

    @Transactional
    public void handle(JsonNode n) {
        String type = n.path("eventType").asText();
        String title = n.path("title").asText("an incident");
        Long incidentId = n.hasNonNull("incidentId") ? n.get("incidentId").asLong() : null;
        List<Notification> out = new ArrayList<>();
        switch (type) {
            case "ReportCreated" -> users(out, n, "REPORT_RECEIVED", "Report received",
                    "We received your report “" + title + "”. It is being checked against existing incidents.", null);
            case "IncidentCreated" -> users(out, n, "INCIDENT_PUBLISHED", "Your incident is public",
                    "“" + title + "” is now visible in the public feed as incident #" + incidentId + ".", incidentId);
            case "ReportGroupingSuggested" -> users(out, n, "DUPLICATE_SUGGESTED", "Is this the same problem?",
                    "Your report looks similar to “" + n.path("candidateTitle").asText() + "”. Open your dashboard to confirm or keep it separate.",
                    n.path("candidateIncidentId").asLong());
            case "ReportLinkedToIncident" -> users(out, n, "REPORT_LINKED", "Report linked",
                    "Your report was added to incident #" + incidentId + ".", incidentId);
            case "CitizenConfirmedIncident" -> users(out, n, "INCIDENT_CONFIRMED", "A neighbour confirmed this incident",
                    "“" + title + "” now has " + n.path("confirmationCount").asInt() + " confirmation(s).", incidentId);
            case "OrganizationNotified" -> {
                Notification o = base("INCIDENT_FOR_ORG", n.path("reason").asText().equals("REOPENED") ? "Incident reopened" : "New incident for your organization",
                        "“" + title + "” in " + n.path("governorate").asText() + " needs your attention.", incidentId);
                o.setOrganizationId(n.path("organizationId").asLong());
                out.add(o);
            }
            case "IncidentStatusChanged" -> {
                boolean updateOnly = n.path("updateOnly").asBoolean(false);
                String newStatus = n.path("newStatus").asText();
                if (!updateOnly && newStatus.equals("RESOLVED")) break;
                String note = n.hasNonNull("note") ? " " + n.get("note").asText() : "";
                if (updateOnly) users(out, n, "INCIDENT_UPDATE", "Update on “" + title + "”", n.path("actor").asText() + ":" + note, incidentId);
                else users(out, n, "STATUS_CHANGED", "Status: " + pretty(newStatus),
                        "“" + title + "” moved from " + pretty(n.path("oldStatus").asText()) + " to " + pretty(newStatus) + "." + note, incidentId);
            }
            case "IncidentResolved" -> users(out, n, "INCIDENT_RESOLVED", "Incident resolved",
                    "“" + title + "” was marked as resolved by " + n.path("actor").asText() + ".", incidentId);
            default -> log.debug("Ignoring event {}", type);
        }
        if (out.isEmpty()) return;
        repo.saveAll(out);
        out.forEach(x -> emit(toDto(x)));
        log.info("{} -> {} notification(s)", type, out.size());
    }

    private void users(List<Notification> out, JsonNode n, String type, String title, String message, Long incidentId) {
        for (JsonNode id : n.path("recipientUserIds")) {
            Notification x = base(type, title, message, incidentId);
            x.setUserId(id.asLong());
            out.add(x);
        }
    }

    private Notification base(String type, String title, String message, Long incidentId) {
        Notification x = new Notification();
        x.setType(type); x.setTitle(title); x.setMessage(message); x.setIncidentId(incidentId);
        return x;
    }

    private synchronized void emit(NotificationDto dto) { sink.tryEmitNext(dto); }

    private static String pretty(String status) { return status.toLowerCase().replace('_', ' '); }

    @Transactional(readOnly = true)
    public List<NotificationDto> list(CurrentUser u) {
        List<Notification> all = new ArrayList<>(repo.findTop50ByUserIdOrderByCreatedAtDesc(u.id()));
        if (u.orgId() != null) all.addAll(repo.findTop50ByOrganizationIdOrderByCreatedAtDesc(u.orgId()));
        return all.stream().sorted(Comparator.comparing(Notification::getCreatedAt).reversed()).limit(50).map(this::toDto).toList();
    }

    @Transactional
    public NotificationDto markRead(Long id, CurrentUser u) {
        Notification x = repo.findById(id).orElseThrow(() -> ApiException.notFound("Notification not found"));
        boolean mine = u.id().equals(x.getUserId()) || (x.getOrganizationId() != null && x.getOrganizationId().equals(u.orgId()));
        if (!mine) throw ApiException.forbidden("Not your notification");
        x.setRead(true);
        return toDto(repo.save(x));
    }

    @Transactional
    public int markAllRead(CurrentUser u) {
        List<Notification> unread = new ArrayList<>(repo.findByUserIdAndReadFalse(u.id()));
        if (u.orgId() != null) unread.addAll(repo.findByOrganizationIdAndReadFalse(u.orgId()));
        unread.forEach(x -> x.setRead(true));
        repo.saveAll(unread);
        return unread.size();
    }

    private NotificationDto toDto(Notification x) {
        return new NotificationDto(x.getId(), x.getUserId(), x.getOrganizationId(), x.getType(), x.getTitle(), x.getMessage(),
                x.getIncidentId(), x.isRead(), x.getCreatedAt());
    }
}
