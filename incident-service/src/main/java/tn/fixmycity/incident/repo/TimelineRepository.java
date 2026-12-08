package tn.fixmycity.incident.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.incident.model.TimelineEntry;

import java.util.List;

public interface TimelineRepository extends JpaRepository<TimelineEntry, Long> {
    List<TimelineEntry> findByIncidentIdOrderByCreatedAtAsc(Long incidentId);
    List<TimelineEntry> findByToStatus(String toStatus);
}
