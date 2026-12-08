package tn.fixmycity.organization.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.organization.model.Technician;

import java.util.List;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {
    List<Technician> findByOrganizationIdOrderByFullName(Long organizationId);
}
