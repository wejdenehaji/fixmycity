package tn.fixmycity.report.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.report.model.Report;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByCitizenIdOrderByCreatedAtDesc(Long citizenId);
}
