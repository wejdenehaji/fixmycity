package tn.fixmycity.incident.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.incident.model.Participant;
import tn.fixmycity.incident.model.ParticipantType;

import java.util.Collection;
import java.util.List;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    boolean existsByIncidentIdAndUserIdAndType(Long incidentId, Long userId, ParticipantType type);
    boolean existsByReportId(Long reportId);
    List<Participant> findByIncidentId(Long incidentId);
    List<Participant> findByIncidentIdAndUserId(Long incidentId, Long userId);
    List<Participant> findByUserIdAndTypeIn(Long userId, Collection<ParticipantType> types);
    void deleteByIncidentIdAndUserIdAndType(Long incidentId, Long userId, ParticipantType type);
}
