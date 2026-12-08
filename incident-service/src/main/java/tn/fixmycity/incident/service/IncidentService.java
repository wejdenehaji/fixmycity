package tn.fixmycity.incident.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fixmycity.incident.common.*;
import tn.fixmycity.incident.dto.Dtos.*;
import tn.fixmycity.incident.model.*;
import tn.fixmycity.incident.repo.*;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static tn.fixmycity.incident.common.EventPublisher.map;
import static tn.fixmycity.incident.model.Status.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class IncidentService {
    public static final double DUP_RADIUS_KM = 1.0;
    public static final double CONFIRM_RADIUS_KM = 5.0;
    public static final int DUP_WINDOW_HOURS = 72;
    public static final int COMMUNITY_THRESHOLD = 2;
    public static final int REOPEN_DAYS = 14;

    private static final Map<Status, Set<Status>> ORG_TRANSITIONS = Map.of(
            REPORTED, Set.of(UNDER_VERIFICATION, ACKNOWLEDGED),
            UNDER_VERIFICATION, Set.of(ACKNOWLEDGED),
            COMMUNITY_CONFIRMED, Set.of(ACKNOWLEDGED),
            SENT_TO_ORGANIZATION, Set.of(UNDER_VERIFICATION, ACKNOWLEDGED),
            ACKNOWLEDGED, Set.of(IN_PROGRESS, RESOLVED),
            IN_PROGRESS, Set.of(RESOLVED),
            REOPENED, Set.of(ACKNOWLEDGED, IN_PROGRESS),
            RESOLVED, Set.of());

    private final IncidentRepository incidents;
    private final ParticipantRepository participants;
    private final TimelineRepository timeline;
    private final SuggestionRepository suggestions;
    private final EventPublisher events;
    private final OrganizationClient orgs;
    private final ObjectMapper mapper;

    @Transactional
    public void handleReportCreated(JsonNode n) {
        long reportId = n.path("reportId").asLong();
        if (participants.existsByReportId(reportId) || suggestions.existsByReportId(reportId)) {
            log.info("Report {} already processed, ignoring duplicate delivery", reportId);
            return;
        }
        Category cat = Category.valueOf(n.path("category").asText());
        Double lat = n.hasNonNull("latitude") ? n.get("latitude").asDouble() : null;
        Double lng = n.hasNonNull("longitude") ? n.get("longitude").asDouble() : null;
        Match match = findCandidate(cat, n.path("governorate").asText(), text(n, "delegation"), text(n, "neighborhood"), lat, lng);
        if (match != null) createSuggestion(n, match);
        else createIncident(n);
    }

    private record Match(Incident incident, double distanceKm) {}

    private Match findCandidate(Category cat, String gov, String delegation, String neighborhood, Double lat, Double lng) {
        Instant since = Instant.now().minus(DUP_WINDOW_HOURS, ChronoUnit.HOURS);
        Match best = null;
        for (Incident i : incidents.findByCategoryAndGovernorateAndStatusNotAndCreatedAtAfter(cat, gov, RESOLVED, since)) {
            Double d = null;
            if (lat != null && lng != null && i.getExactLatitude() != null) {
                double km = Geo.km(lat, lng, i.getExactLatitude(), i.getExactLongitude());
                if (km <= DUP_RADIUS_KM) d = km;
            } else if (same(delegation, i.getDelegation()) && same(neighborhood, i.getNeighborhood())) {
                d = 0.0;
            }
            if (d != null && (best == null || d < best.distanceKm())) best = new Match(i, d);
        }
        return best;
    }

    private void createSuggestion(JsonNode n, Match m) {
        GroupingSuggestion s = new GroupingSuggestion();
        s.setReportId(n.path("reportId").asLong());
        s.setCitizenId(n.path("citizenId").asLong());
        s.setCandidateIncidentId(m.incident().getId());
        s.setDistanceKm(Math.round(m.distanceKm() * 100.0) / 100.0);
        s.setReportTitle(n.path("title").asText());
        s.setPayload(n.toString());
        suggestions.save(s);
        events.publish("ReportGroupingSuggested", "report.grouping.suggested", map(
                "suggestionId", s.getId(), "reportId", s.getReportId(), "citizenId", s.getCitizenId(),
                "candidateIncidentId", m.incident().getId(), "candidateTitle", m.incident().getTitle(),
                "distanceKm", s.getDistanceKm(), "recipientUserIds", List.of(s.getCitizenId())));
    }

    private Incident createIncident(JsonNode n) {
        Incident i = new Incident();
        Category cat = Category.valueOf(n.path("category").asText());
        i.setCategory(cat);
        i.setTitle(n.path("title").asText());
        i.setDescription(text(n, "description"));
        Governorates.Gov gov = Governorates.find(n.path("governorate").asText());
        i.setGovernorate(gov != null ? gov.name() : n.path("governorate").asText());
        i.setDelegation(text(n, "delegation"));
        i.setNeighborhood(text(n, "neighborhood"));
        i.setStreet(text(n, "street"));
        i.setPhotoUrl(text(n, "photoUrl"));
        if (n.hasNonNull("latitude") && n.hasNonNull("longitude")) {
            i.setExactLatitude(n.get("latitude").asDouble());
            i.setExactLongitude(n.get("longitude").asDouble());
            i.setPublicLatitude(Geo.round2(i.getExactLatitude()));
            i.setPublicLongitude(Geo.round2(i.getExactLongitude()));
        } else if (gov != null) {
            Random rnd = new Random((i.getTitle() + i.getGovernorate()).hashCode());
            i.setPublicLatitude(Geo.round2(gov.latitude() + (rnd.nextDouble() - 0.5) * 0.12));
            i.setPublicLongitude(Geo.round2(gov.longitude() + (rnd.nextDouble() - 0.5) * 0.12));
            i.setApproximateLocation(true);
        }
        OrganizationClient.Routing r = orgs.route(cat);
        i.setOrganizationId(r.organizationId());
        i.setOrganizationName(r.name());
        i.setStatus(REPORTED);
        i.setReportCount(1);
        incidents.save(i);

        long citizenId = n.path("citizenId").asLong();
        participants.save(new Participant(i.getId(), citizenId, ParticipantType.REPORTER, n.path("reportId").asLong()));
        addTimeline(i.getId(), TimelineKind.STATUS, null, REPORTED.name(),
                "Report published.", "FixMyCity", "SYSTEM");
        events.publish("IncidentCreated", "incident.created", map(
                "incidentId", i.getId(), "reportId", n.path("reportId").asLong(), "citizenId", citizenId,
                "category", cat.name(), "title", i.getTitle(), "governorate", i.getGovernorate(),
                "organizationId", i.getOrganizationId(), "recipientUserIds", List.of(citizenId)));
        return i;
    }

    @Transactional
    public IncidentSummary acceptSuggestion(Long suggestionId, CurrentUser u) {
        GroupingSuggestion s = ownPending(suggestionId, u);
        Incident i = get(s.getCandidateIncidentId());
        participants.save(new Participant(i.getId(), u.id(), ParticipantType.REPORTER, s.getReportId()));
        i.setReportCount(i.getReportCount() + 1);
        i.setUpdatedAt(Instant.now());
        incidents.save(i);
        s.setStatus(SuggestionStatus.ACCEPTED);
        suggestions.save(s);
        addTimeline(i.getId(), TimelineKind.SYSTEM, null, null, "Another report linked.", "FixMyCity", "SYSTEM");
        events.publish("ReportLinkedToIncident", "report.linked", map(
                "reportId", s.getReportId(), "incidentId", i.getId(), "citizenId", u.id(), "title", i.getTitle(),
                "recipientUserIds", List.of(u.id())));
        checkCommunity(i);
        return Mappers.summary(i);
    }

    @Transactional
    public IncidentSummary rejectSuggestion(Long suggestionId, CurrentUser u) {
        GroupingSuggestion s = ownPending(suggestionId, u);
        s.setStatus(SuggestionStatus.REJECTED);
        suggestions.save(s);
        try {
            return Mappers.summary(createIncident(mapper.readTree(s.getPayload())));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Corrupt suggestion payload", e);
        }
    }

    private GroupingSuggestion ownPending(Long id, CurrentUser u) {
        GroupingSuggestion s = suggestions.findById(id).orElseThrow(() -> ApiException.notFound("Suggestion not found"));
        if (!s.getCitizenId().equals(u.id())) throw ApiException.forbidden("This suggestion belongs to another citizen");
        if (s.getStatus() != SuggestionStatus.PENDING) throw ApiException.conflict("This suggestion was already answered");
        return s;
    }

    @Transactional(readOnly = true)
    public List<SuggestionDto> mySuggestions(CurrentUser u) {
        return suggestions.findByCitizenIdAndStatusOrderByCreatedAtDesc(u.id(), SuggestionStatus.PENDING).stream().map(s -> {
            Incident c = incidents.findById(s.getCandidateIncidentId()).orElse(null);
            return new SuggestionDto(s.getId(), s.getReportId(), s.getReportTitle(), s.getCandidateIncidentId(),
                    c == null ? "(removed)" : c.getTitle(), c == null ? null : c.getStatus().name(), s.getDistanceKm(), s.getCreatedAt());
        }).toList();
    }

    @Transactional
    public void confirm(Long id, CurrentUser u, ConfirmRequest req) {
        Incident i = get(id);
        if (i.getStatus() == RESOLVED) throw ApiException.badRequest("This incident is already resolved");
        if (participants.existsByIncidentIdAndUserIdAndType(id, u.id(), ParticipantType.REPORTER)
                || participants.existsByIncidentIdAndUserIdAndType(id, u.id(), ParticipantType.CONFIRMER))
            throw ApiException.conflict("You already reported or confirmed this incident");
        Double lat = req == null ? null : req.latitude(), lng = req == null ? null : req.longitude();
        if (!isNearby(i, u, lat, lng)) throw ApiException.forbidden("Only citizens near the incident (same governorate, or within 5 km) can confirm it");
        participants.save(new Participant(id, u.id(), ParticipantType.CONFIRMER, null));
        i.setConfirmationCount(i.getConfirmationCount() + 1);
        i.setUpdatedAt(Instant.now());
        incidents.save(i);
        addTimeline(id, TimelineKind.SYSTEM, null, null, "Confirmed by a neighbour (" + i.getConfirmationCount() + ").", "FixMyCity", "SYSTEM");
        List<Long> recipients = recipients(i);
        recipients.remove(u.id());
        events.publish("CitizenConfirmedIncident", "incident.confirmed", map(
                "incidentId", id, "title", i.getTitle(), "confirmationCount", i.getConfirmationCount(),
                "confirmedBy", u.id(), "recipientUserIds", recipients));
        checkCommunity(i);
    }

    private boolean isNearby(Incident i, CurrentUser u, Double lat, Double lng) {
        if (lat != null && lng != null) {
            Double ilat = i.getExactLatitude() != null ? i.getExactLatitude() : i.getPublicLatitude();
            Double ilng = i.getExactLongitude() != null ? i.getExactLongitude() : i.getPublicLongitude();
            if (ilat != null && ilng != null) {
                double limit = i.isApproximateLocation() ? CONFIRM_RADIUS_KM * 3 : CONFIRM_RADIUS_KM;
                if (Geo.km(lat, lng, ilat, ilng) <= limit) return true;
            }
        }
        return u.governorate() != null && u.governorate().equalsIgnoreCase(i.getGovernorate());
    }

    @Transactional
    public void follow(Long id, CurrentUser u) {
        get(id);
        if (!participants.existsByIncidentIdAndUserIdAndType(id, u.id(), ParticipantType.FOLLOWER))
            participants.save(new Participant(id, u.id(), ParticipantType.FOLLOWER, null));
    }

    @Transactional
    public void unfollow(Long id, CurrentUser u) { participants.deleteByIncidentIdAndUserIdAndType(id, u.id(), ParticipantType.FOLLOWER); }

    @Transactional
    public void reopen(Long id, String reason, CurrentUser u) {
        Incident i = get(id);
        boolean involved = participants.existsByIncidentIdAndUserIdAndType(id, u.id(), ParticipantType.REPORTER)
                || participants.existsByIncidentIdAndUserIdAndType(id, u.id(), ParticipantType.CONFIRMER);
        if (!involved) throw ApiException.forbidden("Only citizens who reported or confirmed this incident can reopen it");
        if (i.getStatus() != RESOLVED) throw ApiException.badRequest("Only resolved incidents can be reopened");
        if (i.getResolvedAt() != null && i.getResolvedAt().isBefore(Instant.now().minus(REOPEN_DAYS, ChronoUnit.DAYS)))
            throw ApiException.badRequest("This incident was resolved more than " + REOPEN_DAYS + " days ago. Please file a new report.");
        transition(i, REOPENED, "Reopened by a citizen: " + reason.trim(), "A citizen", "CITIZEN");
        events.publish("OrganizationNotified", "organization.notified", map(
                "incidentId", id, "organizationId", i.getOrganizationId(), "organizationName", i.getOrganizationName(),
                "title", i.getTitle(), "governorate", i.getGovernorate(), "category", i.getCategory().name(), "reason", "REOPENED"));
    }

    @Transactional
    public void acknowledge(Long id, String message, CurrentUser u) {
        changeStatus(id, ACKNOWLEDGED, blank(message) ? "Received. We are looking into it." : message, u);
    }

    @Transactional
    public void changeStatus(Long id, Status target, String message, CurrentUser u) {
        Incident i = get(id);
        if (!canManage(i, u)) throw ApiException.forbidden("This incident is not assigned to you or your organization");
        if (target == ACKNOWLEDGED && !canAdminister(i, u)) throw ApiException.forbidden("Only organization administrators can acknowledge an incident");
        if (!ORG_TRANSITIONS.getOrDefault(i.getStatus(), Set.of()).contains(target))
            throw ApiException.badRequest("Cannot move an incident from " + i.getStatus() + " to " + target);
        if (target == RESOLVED && blank(message)) throw ApiException.badRequest("Add a short resolution note for the public timeline");
        transition(i, target, message, actorLabel(i, u), u.role());
    }

    @Transactional
    public void postUpdate(Long id, String message, CurrentUser u) {
        Incident i = get(id);
        if (!canManage(i, u)) throw ApiException.forbidden("This incident is not assigned to you or your organization");
        addTimeline(id, TimelineKind.UPDATE, null, null, message.trim(), actorLabel(i, u), u.role());
        i.setUpdatedAt(Instant.now());
        incidents.save(i);
        publishUpdate(i, message.trim(), actorLabel(i, u));
    }

    @Transactional
    public void assign(Long id, Long technicianId, String technicianName, CurrentUser u) {
        Incident i = get(id);
        if (!canAdminister(i, u)) throw ApiException.forbidden("Only organization administrators can assign technicians");
        i.setAssignedTechnicianId(technicianId);
        i.setAssignedTechnicianName(technicianName.trim());
        i.setUpdatedAt(Instant.now());
        incidents.save(i);
        addTimeline(id, TimelineKind.ASSIGNMENT, null, null, "Technician assigned.", actorLabel(i, u), u.role());
        publishUpdate(i, "Technician assigned.", actorLabel(i, u));
    }

    private void publishUpdate(Incident i, String note, String actor) {
        events.publish("IncidentStatusChanged", "incident.status.changed", map(
                "incidentId", i.getId(), "title", i.getTitle(), "category", i.getCategory().name(), "governorate", i.getGovernorate(),
                "oldStatus", i.getStatus().name(), "newStatus", i.getStatus().name(), "note", note, "actor", actor,
                "organizationId", i.getOrganizationId(), "updateOnly", true, "recipientUserIds", recipients(i)));
    }

    private void checkCommunity(Incident i) {
        int supporters = i.getReportCount() + i.getConfirmationCount();
        if (supporters >= COMMUNITY_THRESHOLD && (i.getStatus() == REPORTED || i.getStatus() == UNDER_VERIFICATION)) {
            transition(i, COMMUNITY_CONFIRMED, "Confirmed by " + supporters + " citizens.", "FixMyCity", "SYSTEM");
            transition(i, SENT_TO_ORGANIZATION, "Sent to " + i.getOrganizationName() + ".", "FixMyCity", "SYSTEM");
            events.publish("OrganizationNotified", "organization.notified", map(
                    "incidentId", i.getId(), "organizationId", i.getOrganizationId(), "organizationName", i.getOrganizationName(),
                    "title", i.getTitle(), "governorate", i.getGovernorate(), "category", i.getCategory().name(), "reason", "COMMUNITY_CONFIRMED"));
        }
    }

    private void transition(Incident i, Status to, String note, String actorName, String actorRole) {
        Status from = i.getStatus();
        Instant now = Instant.now();
        i.setStatus(to);
        i.setUpdatedAt(now);
        if (to == RESOLVED) i.setResolvedAt(now);
        if (to == REOPENED) i.setResolvedAt(null);
        incidents.save(i);
        addTimeline(i.getId(), TimelineKind.STATUS, from.name(), to.name(), note, actorName, actorRole);
        Map<String, Object> payload = map(
                "incidentId", i.getId(), "title", i.getTitle(), "category", i.getCategory().name(), "governorate", i.getGovernorate(),
                "oldStatus", from.name(), "newStatus", to.name(), "note", note, "actor", actorName,
                "organizationId", i.getOrganizationId(), "updateOnly", false, "recipientUserIds", recipients(i));
        events.publish("IncidentStatusChanged", "incident.status.changed", payload);
        if (to == RESOLVED) events.publish("IncidentResolved", "incident.resolved", payload);
    }

    private void addTimeline(Long incidentId, TimelineKind kind, String from, String to, String message, String actor, String role) {
        TimelineEntry t = new TimelineEntry();
        t.setIncidentId(incidentId); t.setKind(kind); t.setFromStatus(from); t.setToStatus(to);
        t.setMessage(message); t.setActorName(actor); t.setActorRole(role);
        timeline.save(t);
    }

    private List<Long> recipients(Incident i) {
        Set<Long> ids = new LinkedHashSet<>();
        participants.findByIncidentId(i.getId()).forEach(p -> ids.add(p.getUserId()));
        if (i.getAssignedTechnicianId() != null) ids.add(i.getAssignedTechnicianId());
        return new ArrayList<>(ids);
    }

    private String actorLabel(Incident i, CurrentUser u) { return u.is("PLATFORM_ADMIN") ? "FixMyCity" : i.getOrganizationName(); }

    private boolean orgAccess(Incident i, CurrentUser u) {
        if (u == null) return false;
        return u.is("PLATFORM_ADMIN") || (u.isOrgStaff() && Objects.equals(u.orgId(), i.getOrganizationId()));
    }
    private boolean canAdminister(Incident i, CurrentUser u) {
        return u != null && (u.is("PLATFORM_ADMIN") || (u.is("ORGANIZATION_ADMIN") && Objects.equals(u.orgId(), i.getOrganizationId())));
    }
    private boolean canManage(Incident i, CurrentUser u) {
        return canAdminister(i, u) || (u != null && u.is("TECHNICIAN") && Objects.equals(u.orgId(), i.getOrganizationId())
                && Objects.equals(u.id(), i.getAssignedTechnicianId()));
    }

    @Transactional(readOnly = true)
    public PageDto<IncidentSummary> list(Category c, String gov, Status s, String q, int page, int size) {
        Pageable pg = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Incident> p = incidents.findAll(IncidentSpecs.filter(c, gov, s, q, null, null), pg);
        return new PageDto<>(p.getContent().stream().map(Mappers::summary).toList(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    @Transactional(readOnly = true)
    public IncidentDetail detail(Long id, CurrentUser u) {
        Incident i = get(id);
        boolean reporter = false, confirmed = false, following = false;
        if (u != null) {
            for (Participant p : participants.findByIncidentIdAndUserId(id, u.id())) {
                switch (p.getType()) {
                    case REPORTER -> reporter = true;
                    case CONFIRMER -> confirmed = true;
                    case FOLLOWER -> following = true;
                }
            }
        }
        boolean citizen = u != null && u.is("CITIZEN");
        boolean canConfirm = citizen && !reporter && !confirmed && i.getStatus() != RESOLVED && isNearby(i, u, null, null);
        boolean canReopen = citizen && (reporter || confirmed) && i.getStatus() == RESOLVED && i.getResolvedAt() != null
                && i.getResolvedAt().isAfter(Instant.now().minus(REOPEN_DAYS, ChronoUnit.DAYS));
        Viewer viewer = new Viewer(u != null, reporter, confirmed, following, canConfirm, canReopen, canManage(i, u), canAdminister(i, u));
        PrivateInfo priv = orgAccess(i, u) ? new PrivateInfo(i.getStreet(), i.getExactLatitude(), i.getExactLongitude(),
                i.getAssignedTechnicianId(), i.getAssignedTechnicianName()) : null;
        List<TimelineItem> tl = timeline.findByIncidentIdOrderByCreatedAtAsc(id).stream().map(Mappers::item).toList();
        return new IncidentDetail(Mappers.summary(i), i.getDescription(), i.getPhotoUrl(), i.getOrganizationId(), tl, viewer, priv);
    }

    @Transactional(readOnly = true)
    public List<MineRow> mine(CurrentUser u) {
        Map<Long, Set<String>> roles = new LinkedHashMap<>();
        for (Participant p : participants.findByUserIdAndTypeIn(u.id(), List.of(ParticipantType.values())))
            roles.computeIfAbsent(p.getIncidentId(), k -> new LinkedHashSet<>()).add(p.getType().name());
        return incidents.findAllById(roles.keySet()).stream()
                .sorted(Comparator.comparing(Incident::getUpdatedAt).reversed())
                .map(i -> new MineRow(Mappers.summary(i), new ArrayList<>(roles.get(i.getId())))).toList();
    }

    @Transactional(readOnly = true)
    public List<OrgRow> orgList(CurrentUser u, Status status) {
        Long org = u.is("PLATFORM_ADMIN") ? null : u.orgId();
        if (!u.is("PLATFORM_ADMIN") && org == null) throw ApiException.forbidden("No organization is linked to this account");
        Long tech = u.is("TECHNICIAN") ? u.id() : null;
        return incidents.findAll(IncidentSpecs.filter(null, null, status, null, org, tech), Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(i -> new OrgRow(Mappers.summary(i), i.getAssignedTechnicianName(), i.getStreet())).toList();
    }

    @Transactional(readOnly = true)
    public Stats orgStats(CurrentUser u) {
        if (u.is("PLATFORM_ADMIN")) return stats(null);
        if (u.orgId() == null) throw ApiException.forbidden("No organization is linked to this account");
        return stats(u.orgId());
    }

    @Transactional(readOnly = true)
    public Stats stats(Long orgId) {
        List<Incident> all = orgId == null ? incidents.findAll() : incidents.findByOrganizationId(orgId);
        Map<Long, Instant> ack = new HashMap<>();
        for (TimelineEntry t : timeline.findByToStatus(ACKNOWLEDGED.name())) ack.merge(t.getIncidentId(), t.getCreatedAt(), (a, b) -> a.isBefore(b) ? a : b);
        Instant week = Instant.now().minus(7, ChronoUnit.DAYS);

        long resolved = all.stream().filter(i -> i.getStatus() == RESOLVED).count();
        Double avgRes = avg(all.stream().filter(i -> i.getStatus() == RESOLVED && i.getResolvedAt() != null).map(i -> hours(i.getCreatedAt(), i.getResolvedAt())).toList());
        Double avgAck = avg(all.stream().filter(i -> ack.containsKey(i.getId())).map(i -> hours(i.getCreatedAt(), ack.get(i.getId()))).toList());

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Status s : Status.values()) byStatus.put(s.name(), all.stream().filter(i -> i.getStatus() == s).count());
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Category c : Category.values()) byCategory.put(c.name(), all.stream().filter(i -> i.getCategory() == c).count());

        List<NamedCount> byGov = all.stream().collect(Collectors.groupingBy(Incident::getGovernorate, Collectors.counting()))
                .entrySet().stream().map(e -> new NamedCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(NamedCount::count).reversed().thenComparing(NamedCount::name)).toList();

        List<OrgStat> byOrg = all.stream().collect(Collectors.groupingBy(i -> String.valueOf(i.getOrganizationName()))).entrySet().stream().map(e -> {
            List<Incident> l = e.getValue();
            long res = l.stream().filter(i -> i.getStatus() == RESOLVED).count();
            Double a = avg(l.stream().filter(i -> ack.containsKey(i.getId())).map(i -> hours(i.getCreatedAt(), ack.get(i.getId()))).toList());
            return new OrgStat(e.getKey(), l.size(), l.size() - res, res, a);
        }).sorted(Comparator.comparingLong(OrgStat::total).reversed()).toList();

        return new Stats(all.size(), all.size() - resolved, resolved, all.stream().filter(i -> i.getCreatedAt().isAfter(week)).count(),
                avgRes, avgAck, byStatus, byCategory, byGov, byOrg);
    }

    public MetaDto meta() {
        return new MetaDto(Arrays.stream(Category.values()).map(Enum::name).toList(), Arrays.stream(Status.values()).map(Enum::name).toList(), Governorates.ALL);
    }

    private Incident get(Long id) { return incidents.findById(id).orElseThrow(() -> ApiException.notFound("Incident not found")); }
    private static String text(JsonNode n, String f) { return n.hasNonNull(f) && !n.get(f).asText().isBlank() ? n.get(f).asText() : null; }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    private static boolean same(String a, String b) { return !blank(a) && !blank(b) && a.trim().equalsIgnoreCase(b.trim()); }
    private static double hours(Instant a, Instant b) { return Duration.between(a, b).toMinutes() / 60.0; }
    private static Double avg(List<Double> l) {
        if (l.isEmpty()) return null;
        return Math.round(l.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 10.0) / 10.0;
    }
}
