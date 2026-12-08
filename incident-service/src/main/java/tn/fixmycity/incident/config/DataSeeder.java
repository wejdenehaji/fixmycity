package tn.fixmycity.incident.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.fixmycity.incident.common.Governorates;
import tn.fixmycity.incident.model.*;
import tn.fixmycity.incident.repo.IncidentRepository;
import tn.fixmycity.incident.repo.ParticipantRepository;
import tn.fixmycity.incident.repo.TimelineRepository;
import tn.fixmycity.incident.service.Geo;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Random;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {
    private final IncidentRepository incidents;
    private final ParticipantRepository participants;
    private final TimelineRepository timeline;

    private record Org(long id, String name) {}
    private static final Map<Category, Org> ORGS = Map.of(
            Category.ELECTRICITY, new Org(1, "STEG"), Category.WATER, new Org(2, "SONEDE"), Category.INTERNET, new Org(3, "Tunisie Telecom"),
            Category.TELECOM, new Org(4, "Ooredoo Tunisie"), Category.MUNICIPAL, new Org(5, "Municipal Services"));

    private record Seed(Category cat, String title, String desc, String gov, String del, String neigh, String street, Double lat, Double lng,
                        int daysAgo, String path, long reporter, long[] confirmers) {}

    private static final String FULL = "REPORTED,COMMUNITY_CONFIRMED,SENT_TO_ORGANIZATION,ACKNOWLEDGED,IN_PROGRESS";
    private static final String SENT = "REPORTED,COMMUNITY_CONFIRMED,SENT_TO_ORGANIZATION";

    private static final Seed[] SEEDS = {
        new Seed(Category.INTERNET, "Fibre outage on Route de Tunis",
            "No internet since Tuesday. Shops cannot take card payments.",
            "Sfax", "Sfax Ville", "Route de Tunis", "Route de Tunis km 3", 34.7478, 10.7661, 3, FULL, 4, new long[]{2, 3}),
        new Seed(Category.ELECTRICITY, "Evening power cuts",
            "Power drops every evening, 19:00 to 21:00.",
            "Tunis", "La Goulette", "La Goulette Casino", "Rue Habib Thameur", 36.8183, 10.3056, 6, FULL + ",RESOLVED", 3, new long[]{2, 4}),
        new Seed(Category.WATER, "No water for 36 hours",
            "Whole block dry since Monday night.",
            "Kairouan", "Kairouan Sud", "Cité Ennasr", null, null, null, 2, "REPORTED,COMMUNITY_CONFIRMED,SENT_TO_ORGANIZATION,ACKNOWLEDGED", 4, new long[]{3}),
        new Seed(Category.MUNICIPAL, "Collapsed pavement at Medina entrance",
            "Hole about 40 cm deep. Pedestrians walk on the road.",
            "Sousse", "Sousse Médina", "Médina", "Rue Hédi Chaker", 35.8245, 10.6346, 9, FULL, 2, new long[]{3, 4}),
        new Seed(Category.TELECOM, "No mobile signal on the Corniche",
            "Coverage lost since Saturday's storm.",
            "Bizerte", "Bizerte Nord", "Corniche", null, null, null, 1, "REPORTED", 2, new long[]{}),
        new Seed(Category.WATER, "Burst water main",
            "Street flooded, water running for hours.",
            "Ben Arous", "Ezzahra", "Cité Jardins", "Rue de la République", 36.7437, 10.3050, 5, FULL + ",RESOLVED", 3, new long[]{4}),
        new Seed(Category.ELECTRICITY, "Sparking transformer near school",
            "Loud noise and sparks when it rains.",
            "Gabès", "Gabès Médina", "Jara", null, null, null, 3, "REPORTED,COMMUNITY_CONFIRMED,SENT_TO_ORGANIZATION,ACKNOWLEDGED", 4, new long[]{2}),
        new Seed(Category.INTERNET, "Unstable DSL in Hammamet Nord",
            "Connection drops every few minutes.",
            "Nabeul", "Hammamet", "Hammamet Nord", null, null, null, 7, SENT, 3, new long[]{2}),
        new Seed(Category.MUNICIPAL, "Rubbish uncollected for 3 weeks",
            "Bins overflow along the avenue.",
            "Monastir", "Monastir", "Skanès", null, null, null, 15, FULL + ",RESOLVED,REOPENED", 2, new long[]{3, 4}),
        new Seed(Category.WATER, "Low water pressure in Houmt Souk",
            "No water on upper floors from noon.",
            "Médenine", "Houmt Souk", "Houmt Souk Centre", null, null, null, 4, "REPORTED,UNDER_VERIFICATION", 3, new long[]{}),
        new Seed(Category.TELECOM, "4G drops to 2G every afternoon",
            "Mobile data unusable from 14:00.",
            "Gafsa", "Gafsa Nord", "Cité Ennour", null, null, null, 10, FULL + ",RESOLVED", 4, new long[]{2}),
        new Seed(Category.ELECTRICITY, "Low cable above school road",
            "Sagging cable at head height.",
            "Sidi Bouzid", "Sidi Bouzid Ouest", "Cité Ezzouhour", null, null, null, 2, SENT, 2, new long[]{4}),
        new Seed(Category.INTERNET, "Fibre cut after roadworks",
            "About 40 homes offline since Thursday.",
            "Tunis", "El Menzah", "Menzah 6", "Rue de l'Environnement", 36.8429, 10.1717, 5, FULL + ",RESOLVED", 2, new long[]{3}),
    };

    @Override
    public void run(String... args) {
        if (incidents.count() > 0) return;
        for (int idx = 0; idx < SEEDS.length; idx++) create(SEEDS[idx], idx);
        log.info("Seeded {} sample incidents", SEEDS.length);
    }

    private void create(Seed s, int idx) {
        Instant created = Instant.now().minus(s.daysAgo(), ChronoUnit.DAYS).minus(idx * 37L, ChronoUnit.MINUTES);
        String[] path = s.path().split(",");
        Status last = Status.valueOf(path[path.length - 1]);
        Org org = ORGS.get(s.cat());
        int stepHours = 6 + (idx * 7) % 18;

        Incident i = new Incident();
        i.setCategory(s.cat()); i.setTitle(s.title()); i.setDescription(s.desc());
        i.setGovernorate(s.gov()); i.setDelegation(s.del()); i.setNeighborhood(s.neigh()); i.setStreet(s.street());
        i.setOrganizationId(org.id()); i.setOrganizationName(org.name());
        if (s.lat() != null) {
            i.setExactLatitude(s.lat()); i.setExactLongitude(s.lng());
            i.setPublicLatitude(Geo.round2(s.lat())); i.setPublicLongitude(Geo.round2(s.lng()));
        } else {
            Governorates.Gov g = Governorates.find(s.gov());
            Random rnd = new Random((s.title() + s.gov()).hashCode());
            i.setPublicLatitude(Geo.round2(g.latitude() + (rnd.nextDouble() - 0.5) * 0.12));
            i.setPublicLongitude(Geo.round2(g.longitude() + (rnd.nextDouble() - 0.5) * 0.12));
            i.setApproximateLocation(true);
        }
        i.setCreatedAt(created);
        i.setReportCount(1);
        i.setConfirmationCount(s.confirmers().length);
        i.setStatus(last);
        Instant end = created.plus((long) stepHours * (path.length - 1), ChronoUnit.HOURS);
        i.setUpdatedAt(end);
        if (last == Status.RESOLVED) i.setResolvedAt(end);
        boolean assigned = s.path().contains("IN_PROGRESS") && (org.id() == 3 || org.id() == 1);
        if (assigned) {
            i.setAssignedTechnicianId(org.id() == 3 ? 10L : 11L);
            i.setAssignedTechnicianName(org.id() == 3 ? "Mohamed Gharbi" : "Karim Ben Salah");
        }
        incidents.save(i);

        participants.save(new Participant(i.getId(), s.reporter(), ParticipantType.REPORTER, null));
        for (long c : s.confirmers()) participants.save(new Participant(i.getId(), c, ParticipantType.CONFIRMER, null));

        String prev = null;
        for (int k = 0; k < path.length; k++) {
            TimelineEntry t = new TimelineEntry();
            t.setIncidentId(i.getId()); t.setKind(TimelineKind.STATUS); t.setFromStatus(prev); t.setToStatus(path[k]);
            t.setMessage(message(path[k], org.name())); t.setCreatedAt(created.plus((long) stepHours * k, ChronoUnit.HOURS));
            boolean orgStep = Map.of("ACKNOWLEDGED", 1, "IN_PROGRESS", 1, "RESOLVED", 1, "UNDER_VERIFICATION", 1).containsKey(path[k]);
            t.setActorName(orgStep ? org.name() : "FixMyCity");
            t.setActorRole(orgStep ? "ORGANIZATION_ADMIN" : "SYSTEM");
            timeline.save(t);
            prev = path[k];
        }
    }

    private static String message(String status, String org) {
        return switch (status) {
            case "REPORTED" -> "Report published.";
            case "UNDER_VERIFICATION" -> "Being verified.";
            case "COMMUNITY_CONFIRMED" -> "Confirmed by neighbours.";
            case "SENT_TO_ORGANIZATION" -> "Sent to " + org + ".";
            case "ACKNOWLEDGED" -> org + " acknowledged.";
            case "IN_PROGRESS" -> "Crew on site.";
            case "RESOLVED" -> "Fixed and checked.";
            case "REOPENED" -> "Reopened: problem is back.";
            default -> status;
        };
    }
}
