package tn.fixmycity.incident.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "timeline_entries", indexes = @Index(columnList = "incidentId"))
@Getter @Setter @NoArgsConstructor
public class TimelineEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long incidentId;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private TimelineKind kind;
    private String fromStatus;
    private String toStatus;
    @Column(length = 1000)
    private String message;
    private String actorName;
    private String actorRole;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
