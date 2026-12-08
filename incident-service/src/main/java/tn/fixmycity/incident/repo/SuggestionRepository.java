package tn.fixmycity.incident.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.incident.model.GroupingSuggestion;
import tn.fixmycity.incident.model.SuggestionStatus;

import java.util.List;

public interface SuggestionRepository extends JpaRepository<GroupingSuggestion, Long> {
    boolean existsByReportId(Long reportId);
    List<GroupingSuggestion> findByCitizenIdAndStatusOrderByCreatedAtDesc(Long citizenId, SuggestionStatus status);
}
