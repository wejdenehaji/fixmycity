package tn.fixmycity.notification.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fixmycity.notification.model.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);
    List<Notification> findTop50ByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
    List<Notification> findByUserIdAndReadFalse(Long userId);
    List<Notification> findByOrganizationIdAndReadFalse(Long organizationId);
}
