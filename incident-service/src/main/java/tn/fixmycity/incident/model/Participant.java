package tn.fixmycity.incident.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "participants", indexes = {@Index(columnList = "incidentId"), @Index(columnList = "userId"), @Index(columnList = "reportId")})
@Getter @Setter @NoArgsConstructor
public class Participant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long incidentId;
    @Column(nullable = false)
    private Long userId;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ParticipantType type;
    private Long reportId;
    private Instant createdAt = Instant.now();

    public Participant(Long incidentId, Long userId, ParticipantType type, Long reportId) {
        this.incidentId = incidentId; this.userId = userId; this.type = type; this.reportId = reportId;
    }
}
