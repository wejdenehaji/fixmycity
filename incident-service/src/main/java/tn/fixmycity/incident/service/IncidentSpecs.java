package tn.fixmycity.incident.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tn.fixmycity.incident.model.Category;
import tn.fixmycity.incident.model.Incident;
import tn.fixmycity.incident.model.Status;

import java.util.ArrayList;
import java.util.List;

public final class IncidentSpecs {
    private IncidentSpecs() {}

    public static Specification<Incident> filter(Category category, String governorate, Status status, String q, Long orgId, Long technicianId) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (category != null) p.add(cb.equal(root.get("category"), category));
            if (governorate != null && !governorate.isBlank()) p.add(cb.equal(root.get("governorate"), governorate));
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("title")), like), cb.like(cb.lower(root.get("neighborhood")), like), cb.like(cb.lower(root.get("delegation")), like)));
            }
            if (orgId != null) p.add(cb.equal(root.get("organizationId"), orgId));
            if (technicianId != null) p.add(cb.equal(root.get("assignedTechnicianId"), technicianId));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
