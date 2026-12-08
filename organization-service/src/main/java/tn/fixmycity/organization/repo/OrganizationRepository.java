package tn.fixmycity.organization.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.organization.model.Category;
import tn.fixmycity.organization.model.Organization;

import java.util.Optional;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Optional<Organization> findByCategory(Category category);
}
