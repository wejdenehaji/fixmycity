package tn.fixmycity.incident.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import tn.fixmycity.incident.model.Category;
import tn.fixmycity.incident.model.Incident;
import tn.fixmycity.incident.model.Status;

import java.time.Instant;
import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, Long>, JpaSpecificationExecutor<Incident> {
    List<Incident> findByCategoryAndGovernorateAndStatusNotAndCreatedAtAfter(Category c, String governorate, Status s, Instant since);
    List<Incident> findByOrganizationId(Long organizationId);
}
