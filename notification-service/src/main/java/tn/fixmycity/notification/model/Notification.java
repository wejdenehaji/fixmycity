package tn.fixmycity.notification.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "notifications", indexes = {@Index(columnList = "userId"), @Index(columnList = "organizationId")})
@Getter @Setter @NoArgsConstructor
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long organizationId;
    @Column(nullable = false)
    private String type;
    @Column(nullable = false)
    private String title;
    @Column(length = 600)
    private String message;
    private Long incidentId;
    @Column(name = "is_read", nullable = false)
    private boolean read;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
